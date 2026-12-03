package com.example.stocknote.util;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;

public final class SymbolNormalizer {

    private SymbolNormalizer() {}

    public static void validate(String code) {
        if (code == null || !code.matches("\\d{6}")) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "证券代码必须为 6 位数字");
        }
        inferMarket(code);
    }

    public static String inferMarket(String code) {
        if (code.startsWith("60") || code.startsWith("68")
                || code.startsWith("5") || code.startsWith("11")) {
            return "SH";
        }
        if (code.startsWith("00") || code.startsWith("30")
                || code.startsWith("15") || code.startsWith("16")
                || code.startsWith("18") || code.startsWith("12")) {
            return "SZ";
        }
        throw new BusinessException(ResultCode.INVALID_BUSINESS, "无法识别该代码的市场，请检查代码");
    }

    public static String inferType(String code) {
        if (code.startsWith("11") || code.startsWith("12")) {
            return "CB";
        }
        if (code.startsWith("5") || code.startsWith("15")
                || code.startsWith("16") || code.startsWith("18")) {
            return "ETF";
        }
        return "STOCK";
    }
}
