package vn.pam.core.app.admin.model;

/** 4 thẻ tổng quan admin; revenue = thanh toán SUCCESS trừ khoản hoàn COMPLETED. */
public record AdminOverviewSdo(long operatorCount, long tripCount, long bookingCount, long revenue) {
}
