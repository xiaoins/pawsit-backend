package com.pawsit.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.entity.Booking;
import com.pawsit.mapper.BookingMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定期取消超时未支付订单。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask {

    private final BookingMapper bookingMapper;
    private final AppProperties appProperties;

    @Scheduled(fixedDelay = 300_000, initialDelay = 120_000)
    public void cancelTimeoutOrders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = now.minusMinutes(appProperties.getOrder().getPayTimeoutMinutes());
        List<Booking> timeoutOrders = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getStatus, BookingStatus.PENDING_PAYMENT.name())
                .lt(Booking::getCreateTime, deadline));
        for (Booking booking : timeoutOrders) {
            int rows = bookingMapper.update(null, new LambdaUpdateWrapper<Booking>()
                    .eq(Booking::getId, booking.getId())
                    .eq(Booking::getStatus, BookingStatus.PENDING_PAYMENT.name())
                    .set(Booking::getStatus, BookingStatus.CANCELLED.name())
                    .set(Booking::getCancelTime, now)
                    .set(Booking::getCancelReason, "超时未支付，系统自动取消"));
            if (rows > 0) {
                log.info("订单 {} 超时未支付，已自动取消", booking.getOrderNo());
            }
        }
    }
}
