package com.grade.util;

import java.util.regex.Pattern;

/**
 * 统一的输入校验：页面提交的字段在进入 DAO 之前，都先过这里。
 *
 * 校验规则在《需求规格说明书》的验收标准里逐条对应，
 * 提示语直接面向使用者，不暴露 SQL、堆栈等内部信息。
 */
public final class Validation {

    /** 学号：4~20 位字母或数字 */
    private static final Pattern STUDENT_ID = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    /** 姓名：中文、英文、点、空格，1~50 位 */
    private static final Pattern NAME = Pattern.compile("^[\\u4e00-\\u9fa5A-Za-z·.\\s]{1,50}$");
    /** 科目：中文、英文、数字、括号、点、空格，1~50 位 */
    private static final Pattern SUBJECT = Pattern.compile("^[\\u4e00-\\u9fa5A-Za-z0-9()（）·.\\s]{1,50}$");

    private Validation() {
    }

    /** 学号 */
    public static String checkStudentId(String value) {
        if (isBlank(value)) {
            return "学号不能为空。";
        }
        if (!STUDENT_ID.matcher(value.trim()).matches()) {
            return "学号只能是 4~20 位字母或数字，例如 2024001。";
        }
        return null;
    }

    /** 姓名 */
    public static String checkName(String value) {
        if (isBlank(value)) {
            return "姓名不能为空。";
        }
        if (!NAME.matcher(value.trim()).matches()) {
            return "姓名只能包含中文、英文字母、空格或间隔号，且不超过 50 个字符。";
        }
        return null;
    }

    /** 科目 */
    public static String checkSubject(String value) {
        if (isBlank(value)) {
            return "科目不能为空。";
        }
        if (!SUBJECT.matcher(value.trim()).matches()) {
            return "科目只能包含中文、英文字母、数字、括号，且不超过 50 个字符。";
        }
        return null;
    }

    /** 成绩：0~100 的数字，允许一位小数 */
    public static String checkScore(String value) {
        if (isBlank(value)) {
            return "成绩不能为空。";
        }
        double score;
        try {
            score = Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return "成绩格式不正确，请输入 0~100 之间的数字（如 85 或 85.5）。";
        }
        if (Double.isNaN(score) || Double.isInfinite(score)) {
            return "成绩格式不正确，请输入 0~100 之间的数字。";
        }
        if (score < 0 || score > 100) {
            return "成绩必须在 0 ~ 100 之间。";
        }
        return null;
    }

    /** 登录账号 / 密码的通用长度校验 */
    public static String checkCredential(String value, String label) {
        if (isBlank(value)) {
            return label + "不能为空。";
        }
        if (value.length() > 50) {
            return label + "长度不能超过 50 个字符。";
        }
        if (value.chars().anyMatch(Character::isISOControl)) {
            return label + "包含非法字符。";
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
