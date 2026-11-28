package com.pawsit.service;

import com.pawsit.dto.booking.ServiceAvailabilityVO;
import com.pawsit.entity.ServiceItem;

import java.time.LocalDate;

public interface AvailabilityService {

    ServiceAvailabilityVO availability(Long serviceItemId, LocalDate startDate, LocalDate endDate);

    /**
     * 下单前的真实资源校验：寄养校验场所容量，上门/遛狗校验护理师时段冲突。
     * 需在事务中调用，内部会对场所或服务人员行加锁，避免并发超卖。
     */
    void assertBookable(ServiceItem item, LocalDate startDate, LocalDate endDate, String timeSlot);
}
