package com.grade.servlet;

import com.grade.dao.ScoreDAO;
import com.grade.model.Score;
import com.grade.service.AuditService;
import com.grade.util.AuthUtil;
import com.grade.util.Validation;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 成绩导出：
 *   /export                    导出全部成绩（Excel .xlsx）
 *   /export?studentId=2024001  导出某个学生的成绩单（Excel .xlsx）
 *   /export?format=csv         仍可导出 CSV（UTF-8 带 BOM，Excel 可打开）
 *   /export?pageSize=500       可选：分批读取的每页条数，默认 500
 *
 * 导出内容只包含 学号、姓名、科目、成绩、等级、是否及格 六列（成绩单不需要录入时间）。
 * 全表统一使用「等线」黑色字体（与原成绩文件一致），表头仅加粗，不做彩色填充。
 *
 * 大结果集处理：
 *   - 成绩按页分批从数据库读取（LIMIT/OFFSET），不在内存中持有全表 List；
 *   - Excel / CSV 边读边写出，单批处理完即释放，避免班级人数上千时一次性加载导致 OOM；
 *   - 汇总指标（平均分、及格率）由数据库聚合 SQL 直接计算，不遍历全表。
 */
@WebServlet(name = "ExportServlet", urlPatterns = "/export")
public class ExportServlet extends HttpServlet {

    private final ScoreDAO dao = new ScoreDAO();
    private final AuditService auditService = new AuditService();

    private static final String FONT_NAME = "等线";
    /** 默认每批读取 / 写出的条数 */
    private static final int DEFAULT_PAGE_SIZE = 500;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String studentId = req.getParameter("studentId");
        studentId = studentId == null ? "" : studentId.trim();

        // 学生登录后只能导出自己的成绩单，忽略地址栏里的学号参数
        if (AuthUtil.ROLE_STUDENT.equals(req.getSession().getAttribute(AuthUtil.SESSION_ROLE))) {
            Object self = req.getSession().getAttribute(AuthUtil.SESSION_STUDENT_ID);
            studentId = self == null ? "" : String.valueOf(self);
        } else if (!studentId.isEmpty()) {
            // 教师指定学号时也要校验格式，非法参数不进入查询
            String bad = Validation.checkStudentId(studentId);
            if (bad != null) {
                req.getSession().setAttribute("msg", bad);
                req.getSession().setAttribute("msgType", "danger");
                resp.sendRedirect(req.getContextPath() + "/teacher");
                return;
            }
        }

        int pageSize = parsePageSize(req.getParameter("pageSize"));
        boolean wholeClass = studentId.isEmpty();

        // 审计：谁导出了什么范围的成绩（条数在写出完成后回填）
        auditService.record(req, "导出成绩",
                (wholeClass ? "导出全班成绩" : "导出本人/指定学号 " + studentId) + "（分批读取，每页 " + pageSize + " 条）");

        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"));
        String baseName = wholeClass ? "grades_all_" : "grades_" + studentId + "_";

        if ("csv".equalsIgnoreCase(req.getParameter("format"))) {
            writeCsv(resp, studentId, wholeClass, pageSize, baseName + stamp + ".csv");
        } else {
            writeExcel(resp, studentId, wholeClass, pageSize, baseName + stamp + ".xlsx");
        }
    }

    private static int parsePageSize(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return DEFAULT_PAGE_SIZE;
        }
        try {
            int v = Integer.parseInt(raw.trim());
            if (v < 1) return DEFAULT_PAGE_SIZE;
            return Math.min(v, 2000);
        } catch (NumberFormatException e) {
            return DEFAULT_PAGE_SIZE;
        }
    }

    // ============================ Excel ============================

    private void writeExcel(HttpServletResponse resp, String studentId, boolean wholeClass,
                            int pageSize, String fileName) throws IOException {

        // 直接设置 Content-Type，避免容器给二进制响应追加 charset
        resp.setHeader("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(wholeClass ? "班级成绩表" : "成绩单");
            sheet.setDefaultRowHeightInPoints(20);

            Styles styles = new Styles(wb);

            // 六列：学号、姓名、科目、成绩、等级、是否及格
            final int lastCol = 5;

            // 标题
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(30);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(wholeClass ? "班级成绩表" : "学生成绩单");
            titleCell.setCellStyle(styles.title);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastCol));

            // 表头
            String[] headers = {"学号", "姓名", "科目", "成绩", "等级", "是否及格"};
            Row headRow = sheet.createRow(2);
            headRow.setHeightInPoints(24);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(styles.header);
            }

            // 分批读取并逐批写出，避免一次性加载全表
            int rowIndex = 3;
            long total = 0;
            int offset = 0;
            List<Score> batch;
            while (!(batch = nextBatch(studentId, wholeClass, offset, pageSize)).isEmpty()) {
                for (Score s : batch) {
                    double v = s.getScore() == null ? 0 : s.getScore();
                    Row row = sheet.createRow(rowIndex++);
                    putText(row, 0, s.getStudentId(), styles.body);
                    putText(row, 1, s.getStudentName(), styles.body);
                    putText(row, 2, s.getSubject(), styles.body);

                    Cell scoreCell = row.createCell(3);
                    scoreCell.setCellValue(v);
                    scoreCell.setCellStyle(styles.score);

                    putText(row, 4, levelOf(v), styles.body);
                    putText(row, 5, v >= 60 ? "及格" : "不及格", styles.body);
                }
                total += batch.size();
                offset += batch.size();
            }

            // 副标题：导出时间 / 记录数 / 学号（数据写出后回填条数）
            Row subRow = sheet.createRow(1);
            String sub = "导出时间：" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    + "    共 " + total + " 条记录";
            if (!wholeClass) {
                sub = "学号：" + studentId + "    " + sub;
            }
            Cell subCell = subRow.createCell(0);
            subCell.setCellValue(sub);
            subCell.setCellStyle(styles.subtitle);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, lastCol));

            // 班级汇总（仅导出全部成绩时）：聚合指标走 SQL，不遍历全表
            if (wholeClass && total > 0) {
                double avg = dao.classAverage();
                double passRate = dao.classPassRate();
                Row avgRow = sheet.createRow(rowIndex++);
                putText(avgRow, 0, "班级平均分", styles.summaryLabel);
                Cell avgCell = avgRow.createCell(1);
                avgCell.setCellValue(avg);
                avgCell.setCellStyle(styles.summaryScore);
                sheet.addMergedRegion(new CellRangeAddress(avgRow.getRowNum(), avgRow.getRowNum(), 1, 2));

                Row passRow = sheet.createRow(rowIndex++);
                putText(passRow, 0, "班级及格率", styles.summaryLabel);
                Cell passCell = passRow.createCell(1);
                passCell.setCellValue(passRate / 100.0);
                passCell.setCellStyle(styles.summaryPercent);
                sheet.addMergedRegion(new CellRangeAddress(passRow.getRowNum(), passRow.getRowNum(), 1, 2));
            }

            // 冻结表头、筛选、列宽、打印设置
            int firstDataRow = 3;
            int lastDataRow = rowIndex - 1;
            sheet.createFreezePane(0, 3);
            if (lastDataRow >= firstDataRow) {
                sheet.setAutoFilter(new CellRangeAddress(2, lastDataRow, 0, lastCol));
            }
            int[] widths = {14, 12, 12, 10, 10, 12};
            for (int i = 0; i < widths.length; i++) {
                sheet.setColumnWidth(i, widths[i] * 256);
            }
            sheet.setFitToPage(true);
            sheet.getPrintSetup().setLandscape(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.getPrintSetup().setFitHeight((short) 0);

            wb.write(resp.getOutputStream());
        }
    }

    /** 取下一批成绩；空列表表示已读完 */
    private List<Score> nextBatch(String studentId, boolean wholeClass, int offset, int pageSize) {
        return wholeClass ? dao.findPage(offset, pageSize) : dao.findPageByStudentId(studentId, offset, pageSize);
    }

    /** Excel 单元格样式集合：全表统一使用「等线」字体 */
    private static class Styles {
        final CellStyle title;
        final CellStyle subtitle;
        final CellStyle header;
        final CellStyle body;
        final CellStyle score;
        final CellStyle summaryLabel;
        final CellStyle summaryScore;
        final CellStyle summaryPercent;

        Styles(XSSFWorkbook wb) {
            Font titleFont = font(wb, 16, true, IndexedColors.BLACK);
            title = wb.createCellStyle();
            title.setFont(titleFont);
            title.setAlignment(HorizontalAlignment.LEFT);
            title.setVerticalAlignment(VerticalAlignment.CENTER);

            Font subFont = font(wb, 10, false, IndexedColors.BLACK);
            subtitle = wb.createCellStyle();
            subtitle.setFont(subFont);
            subtitle.setVerticalAlignment(VerticalAlignment.CENTER);

            Font headFont = font(wb, 11, true, IndexedColors.BLACK);
            header = wb.createCellStyle();
            header.setFont(headFont);
            header.setAlignment(HorizontalAlignment.CENTER);
            header.setVerticalAlignment(VerticalAlignment.CENTER);
            border(header);

            Font bodyFont = font(wb, 11, false, IndexedColors.BLACK);
            body = wb.createCellStyle();
            body.setFont(bodyFont);
            body.setVerticalAlignment(VerticalAlignment.CENTER);
            border(body);

            score = wb.createCellStyle();
            score.setFont(bodyFont);
            score.setDataFormat(wb.createDataFormat().getFormat("0.0"));
            score.setAlignment(HorizontalAlignment.CENTER);
            score.setVerticalAlignment(VerticalAlignment.CENTER);
            border(score);

            // 全表统一黑色字体，不做任何彩色填充
            Font sumFont = font(wb, 11, true, IndexedColors.BLACK);
            summaryLabel = wb.createCellStyle();
            summaryLabel.setFont(sumFont);
            summaryLabel.setVerticalAlignment(VerticalAlignment.CENTER);

            summaryScore = wb.createCellStyle();
            summaryScore.setDataFormat(wb.createDataFormat().getFormat("0.00"));
            summaryScore.setFont(sumFont);
            summaryScore.setAlignment(HorizontalAlignment.CENTER);

            summaryPercent = wb.createCellStyle();
            summaryPercent.setDataFormat(wb.createDataFormat().getFormat("0.00%"));
            summaryPercent.setFont(sumFont);
            summaryPercent.setAlignment(HorizontalAlignment.CENTER);
        }

        private Font font(XSSFWorkbook wb, int size, boolean bold, IndexedColors color) {
            Font f = wb.createFont();
            f.setFontName(FONT_NAME);
            f.setFontHeightInPoints((short) size);
            f.setBold(bold);
            f.setColor(color.getIndex());
            return f;
        }

        private void border(CellStyle style) {
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
            style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
            style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        }
    }

    private static void putText(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    // ============================ CSV ============================

    private void writeCsv(HttpServletResponse resp, String studentId, boolean wholeClass,
                          int pageSize, String fileName) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("text/csv;charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

        try (PrintWriter out = resp.getWriter()) {
            // BOM：让 Excel 识别 UTF-8
            out.write('\uFEFF');
            out.println("学号,姓名,科目,成绩,等级,是否及格");
            int offset = 0;
            List<Score> batch;
            while (!(batch = nextBatch(studentId, wholeClass, offset, pageSize)).isEmpty()) {
                for (Score s : batch) {
                    double v = s.getScore() == null ? 0 : s.getScore();
                    out.println(String.join(",",
                            csv(s.getStudentId()),
                            csv(s.getStudentName()),
                            csv(s.getSubject()),
                            String.format("%.1f", v),
                            csv(levelOf(v)),
                            v >= 60 ? "及格" : "不及格"));
                }
                offset += batch.size();
            }
        }
    }

    /** 成绩等级，与页面上的等级标签保持一致 */
    private static String levelOf(double score) {
        if (score >= 90) return "优秀";
        if (score >= 80) return "良好";
        if (score >= 70) return "中等";
        if (score >= 60) return "及格";
        return "不及格";
    }

    /** CSV 字段转义：包含逗号、引号、换行时用双引号包裹 */
    private static String csv(String value) {
        if (value == null) return "";
        String v = value.replace("\"", "\"\"");
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v + "\"";
        }
        return v;
    }
}
