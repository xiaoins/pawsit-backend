package com.pawsit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pawsit.entity.Booking;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface BookingMapper extends BaseMapper<Booking> {

    @Select("SELECT IFNULL(SUM(total_amount), 0) FROM booking WHERE status IN ('PENDING_CONFIRM', 'COMPLETED')")
    BigDecimal sumEffectiveAmount();

    @Select("""
            SELECT IFNULL(SUM(total_amount), 0) FROM booking
            WHERE provider_id = #{providerId} AND status IN ('PENDING_CONFIRM', 'COMPLETED')
            """)
    BigDecimal sumProviderIncome(Long providerId);
}
