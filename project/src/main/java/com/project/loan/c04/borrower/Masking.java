package com.project.loan.c04.borrower;

/*
 * 输出前统一脱敏。
 * 规则与 C01 的 IdentityProfile.maskIdNumber 保持一致：
 * 姓名保留首字，证件号保留前 4 后 4，手机号保留前 3 后 4。
 * C04 只在这里脱敏，任何接口都不返回完整证件号和手机号。
 */
public final class Masking {

    private Masking() {
    }

    public static String realName(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String name = value.trim();
        if (name.length() == 1) {
            return name;
        }
        return name.charAt(0) + "*".repeat(name.length() - 1);
    }

    public static String idNumber(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String number = value.trim();
        if (number.length() <= 8) {
            return "********";
        }
        int visible = 4;
        return number.substring(0, visible)
                + "*".repeat(number.length() - visible * 2)
                + number.substring(number.length() - visible);
    }

    public static String phone(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String phone = value.trim();
        if (phone.length() < 8) {
            return "****";
        }
        return phone.substring(0, 3)
                + "****"
                + phone.substring(phone.length() - 4);
    }
}
