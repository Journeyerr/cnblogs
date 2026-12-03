package com.example.stocknote.util;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.entity.Trade;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CostCalculator {

    private static final int AVG_SCALE = 8;
    private static final int MONEY_SCALE = 2;
    private static final int DISPLAY_SCALE = 4;

    private CostCalculator() {}

    public static class State {
        public int quantity;
        public BigDecimal costAmount = BigDecimal.ZERO;
    }

    public static void applyBuy(Trade trade, State state) {
        BigDecimal fee = nvl(trade.getFee());
        BigDecimal amount = BigDecimal.valueOf(trade.getQuantity())
                .multiply(trade.getPrice())
                .add(fee);

        state.costAmount = state.costAmount.add(amount);
        state.quantity += trade.getQuantity();

        trade.setRealizedPnl(BigDecimal.ZERO.setScale(MONEY_SCALE));
        trade.setCostBasisAfter(avg(state).setScale(DISPLAY_SCALE, RoundingMode.HALF_UP));
        trade.setQuantityAfter(state.quantity);
    }

    public static void applySell(Trade trade, State state) {
        if (state.quantity < trade.getQuantity()) {
            throw new BusinessException(ResultCode.TRADE_CONFLICT,
                    "卖出数量 " + trade.getQuantity() + " 超过当时持仓 " + state.quantity);
        }

        BigDecimal avg = avg(state);
        BigDecimal sellQty = BigDecimal.valueOf(trade.getQuantity());
        BigDecimal fee = nvl(trade.getFee());
        BigDecimal realized = trade.getPrice()
                .multiply(sellQty)
                .subtract(avg.multiply(sellQty))
                .subtract(fee)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

        state.costAmount = state.costAmount.subtract(avg.multiply(sellQty));
        state.quantity -= trade.getQuantity();
        if (state.quantity == 0 && state.costAmount.abs().compareTo(new BigDecimal("0.01")) < 0) {
            state.costAmount = BigDecimal.ZERO;
        }

        trade.setRealizedPnl(realized);
        trade.setCostBasisAfter(state.quantity == 0
                ? BigDecimal.ZERO.setScale(DISPLAY_SCALE)
                : state.costAmount.divide(BigDecimal.valueOf(state.quantity), AVG_SCALE, RoundingMode.HALF_UP)
                    .setScale(DISPLAY_SCALE, RoundingMode.HALF_UP));
        trade.setQuantityAfter(state.quantity);
    }

    private static BigDecimal avg(State state) {
        if (state.quantity <= 0) {
            return BigDecimal.ZERO;
        }
        return state.costAmount.divide(BigDecimal.valueOf(state.quantity), AVG_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
