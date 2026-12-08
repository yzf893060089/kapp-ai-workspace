package com.kapp.trade.infrastructure.persistence.po;

public final class DashboardPOs {

    private DashboardPOs() {}

    public static class SummaryPO {
        private Long totalGmvCents;
        private Long totalOrders;
        private Long paidOrders;
        private Long activeSubscriptions;
        private Long activeVipUsers;
        private Long totalRefundCents;

        public Long getTotalGmvCents() { return totalGmvCents; }
        public void setTotalGmvCents(Long totalGmvCents) { this.totalGmvCents = totalGmvCents; }
        public Long getTotalOrders() { return totalOrders; }
        public void setTotalOrders(Long totalOrders) { this.totalOrders = totalOrders; }
        public Long getPaidOrders() { return paidOrders; }
        public void setPaidOrders(Long paidOrders) { this.paidOrders = paidOrders; }
        public Long getActiveSubscriptions() { return activeSubscriptions; }
        public void setActiveSubscriptions(Long activeSubscriptions) { this.activeSubscriptions = activeSubscriptions; }
        public Long getActiveVipUsers() { return activeVipUsers; }
        public void setActiveVipUsers(Long activeVipUsers) { this.activeVipUsers = activeVipUsers; }
        public Long getTotalRefundCents() { return totalRefundCents; }
        public void setTotalRefundCents(Long totalRefundCents) { this.totalRefundCents = totalRefundCents; }
    }

    public static class ChannelBreakdownPO {
        private String channel;
        private Long orderCount;
        private Long paidCount;
        private Long amountCents;

        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
        public Long getOrderCount() { return orderCount; }
        public void setOrderCount(Long orderCount) { this.orderCount = orderCount; }
        public Long getPaidCount() { return paidCount; }
        public void setPaidCount(Long paidCount) { this.paidCount = paidCount; }
        public Long getAmountCents() { return amountCents; }
        public void setAmountCents(Long amountCents) { this.amountCents = amountCents; }
    }

    public static class PlanBreakdownPO {
        private String planCode;
        private String planName;
        private String billingMode;
        private Long orderCount;
        private Long paidCount;
        private Long amountCents;

        public String getPlanCode() { return planCode; }
        public void setPlanCode(String planCode) { this.planCode = planCode; }
        public String getPlanName() { return planName; }
        public void setPlanName(String planName) { this.planName = planName; }
        public String getBillingMode() { return billingMode; }
        public void setBillingMode(String billingMode) { this.billingMode = billingMode; }
        public Long getOrderCount() { return orderCount; }
        public void setOrderCount(Long orderCount) { this.orderCount = orderCount; }
        public Long getPaidCount() { return paidCount; }
        public void setPaidCount(Long paidCount) { this.paidCount = paidCount; }
        public Long getAmountCents() { return amountCents; }
        public void setAmountCents(Long amountCents) { this.amountCents = amountCents; }
    }
}
