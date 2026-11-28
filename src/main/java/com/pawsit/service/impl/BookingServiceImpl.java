package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.UserContext;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.common.enums.PayChannel;
import com.pawsit.common.enums.ServiceType;
import com.pawsit.common.enums.UserRole;
import com.pawsit.config.AppProperties;
import com.pawsit.dto.admin.AdminBookingQuery;
import com.pawsit.dto.booking.BookingCreateRequest;
import com.pawsit.dto.booking.BookingQuery;
import com.pawsit.dto.booking.BookingVO;
import com.pawsit.dto.booking.CancelRequest;
import com.pawsit.dto.booking.FeedingRecordRequest;
import com.pawsit.dto.booking.PayRequest;
import com.pawsit.dto.booking.QuoteRequest;
import com.pawsit.dto.booking.QuoteResponse;
import com.pawsit.dto.booking.ReviewQuery;
import com.pawsit.dto.booking.ReviewRequest;
import com.pawsit.dto.booking.ReviewVO;
import com.pawsit.entity.Booking;
import com.pawsit.entity.FeedingRecord;
import com.pawsit.entity.PaymentRecord;
import com.pawsit.entity.Pet;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.Review;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.SysUser;
import com.pawsit.entity.Venue;
import com.pawsit.mapper.BookingMapper;
import com.pawsit.mapper.FeedingRecordMapper;
import com.pawsit.mapper.PaymentRecordMapper;
import com.pawsit.mapper.PetMapper;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.ReviewMapper;
import com.pawsit.mapper.ServiceItemMapper;
import com.pawsit.mapper.SysUserMapper;
import com.pawsit.mapper.VenueMapper;
import com.pawsit.service.AvailabilityService;
import com.pawsit.service.BookingService;
import com.pawsit.service.ProviderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final DateTimeFormatter ORDER_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final BookingMapper bookingMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final ProviderProfileMapper providerProfileMapper;
    private final PetMapper petMapper;
    private final VenueMapper venueMapper;
    private final SysUserMapper sysUserMapper;
    private final ReviewMapper reviewMapper;
    private final FeedingRecordMapper feedingRecordMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final ProviderService providerService;
    private final AvailabilityService availabilityService;
    private final AppProperties appProperties;

    @Override
    public QuoteResponse quote(QuoteRequest request) {
        ServiceItem item = requireOnSale(request.getServiceItemId());
        providerService.requireApproved(item.getProviderId());
        FeeResult fee = calculateFee(item, request.getStartDate(), request.getEndDate(), request.getVisitsPerDay());

        QuoteResponse response = new QuoteResponse();
        response.setServiceItemId(item.getId());
        response.setServiceName(item.getName());
        response.setServiceType(item.getType());
        response.setServiceTypeText(ServiceType.from(item.getType()).getDescription());
        response.setUnit(item.getUnit());
        response.setUnitPrice(item.getPrice());
        response.setDays(fee.days());
        response.setVisitsPerDay(fee.visitsPerDay());
        response.setBaseAmount(fee.baseAmount());
        response.setServiceFee(fee.serviceFee());
        response.setFeeRate(fee.feeRate());
        response.setTotalAmount(fee.totalAmount());
        response.setDescription(fee.description());
        return response;
    }

    @Override
    @Transactional
    public BookingVO create(BookingCreateRequest request) {
        ServiceItem item = requireOnSale(request.getServiceItemId());
        providerService.requireApproved(item.getProviderId());

        Pet pet = petMapper.selectById(request.getPetId());
        if (pet == null) {
            throw new BusinessException("宠物不存在");
        }
        if (!pet.getOwnerId().equals(UserContext.userId())) {
            throw new BusinessException(403, "只能为自己的宠物预约服务");
        }
        if (item.getVenueId() != null) {
            Venue venue = venueMapper.selectById(item.getVenueId());
            if (venue == null || !"OPEN".equals(venue.getStatus())) {
                throw new BusinessException("寄养场所暂不可用");
            }
        }

        FeeResult fee = calculateFee(item, request.getStartDate(), request.getEndDate(), request.getVisitsPerDay());
        availabilityService.assertBookable(item, request.getStartDate(), request.getEndDate(), request.getTimeSlot());

        Booking booking = new Booking();
        booking.setOrderNo(genOrderNo());
        booking.setOwnerId(UserContext.userId());
        booking.setProviderId(item.getProviderId());
        booking.setVenueId(item.getVenueId());
        booking.setServiceItemId(item.getId());
        booking.setPetId(pet.getId());
        booking.setServiceType(item.getType());
        booking.setServiceName(item.getName());
        booking.setStartDate(request.getStartDate());
        booking.setEndDate(request.getEndDate());
        booking.setDays(fee.days());
        booking.setVisitsPerDay(fee.visitsPerDay());
        booking.setTimeSlot(request.getTimeSlot());
        booking.setUnitPrice(item.getPrice());
        booking.setBaseAmount(fee.baseAmount());
        booking.setServiceFee(fee.serviceFee());
        booking.setTotalAmount(fee.totalAmount());
        booking.setStatus(BookingStatus.PENDING_PAYMENT.name());
        booking.setRemark(request.getRemark());
        bookingMapper.insert(booking);
        log.info("创建订单 {}，金额 {}", booking.getOrderNo(), booking.getTotalAmount());
        return buildVOs(List.of(booking), UserRole.OWNER).get(0);
    }

    @Override
    public PageResult<BookingVO> myPage(BookingQuery query) {
        LambdaQueryWrapper<Booking> wrapper = baseQuery(query)
                .eq(Booking::getOwnerId, UserContext.userId());
        Page<Booking> page = bookingMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(buildVOs(page.getRecords(), UserRole.OWNER),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public BookingVO myDetail(Long id) {
        Booking booking = requireOwner(id);
        return buildVOs(List.of(booking), UserRole.OWNER).get(0);
    }

    @Override
    @Transactional
    public BookingVO pay(Long id, PayRequest request) {
        Booking booking = requireOwner(id);
        if (!BookingStatus.PENDING_PAYMENT.name().equals(booking.getStatus())) {
            throw new BusinessException("当前订单状态不可支付");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = booking.getCreateTime()
                .plusMinutes(appProperties.getOrder().getPayTimeoutMinutes());
        if (deadline.isBefore(now)) {
            updateStatus(booking.getId(), BookingStatus.PENDING_PAYMENT.name(), BookingStatus.CANCELLED.name(),
                    w -> w.set(Booking::getCancelTime, now).set(Booking::getCancelReason, "超时未支付，系统自动取消"));
            throw new BusinessException("订单已超时取消，请重新下单");
        }

        PayChannel channel = StringUtils.hasText(request.getChannel())
                ? PayChannel.valueOf(request.getChannel()) : PayChannel.MOCK;
        int rows = bookingMapper.update(null, new LambdaUpdateWrapper<Booking>()
                .eq(Booking::getId, booking.getId())
                .eq(Booking::getStatus, BookingStatus.PENDING_PAYMENT.name())
                .set(Booking::getStatus, BookingStatus.PENDING_ACCEPT.name())
                .set(Booking::getPaidTime, now)
                .set(Booking::getPayChannel, channel.name()));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }

        PaymentRecord record = new PaymentRecord();
        record.setPayNo("PAY" + LocalDateTime.now().format(ORDER_NO_FORMAT)
                + String.format("%04d", (int) (Math.random() * 10000)));
        record.setBookingId(booking.getId());
        record.setUserId(booking.getOwnerId());
        record.setChannel(channel.name());
        record.setAmount(booking.getTotalAmount());
        record.setStatus("SUCCESS");
        record.setTradeNo("MOCK-" + UUID.randomUUID().toString().substring(0, 18).toUpperCase());
        record.setCreateTime(now);
        paymentRecordMapper.insert(record);

        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.OWNER).get(0);
    }

    @Override
    @Transactional
    public BookingVO cancel(Long id, CancelRequest request) {
        Booking booking = requireOwner(id);
        BookingStatus status = parseStatus(booking.getStatus());
        boolean unpaid = status == BookingStatus.PENDING_PAYMENT;
        boolean paid = status == BookingStatus.PENDING_ACCEPT || status == BookingStatus.ACCEPTED;
        if (!unpaid && !paid) {
            throw new BusinessException("当前订单状态不可取消");
        }
        if (paid && LocalDate.now().isAfter(booking.getStartDate())) {
            throw new BusinessException("服务已开始，无法取消订单");
        }
        LocalDateTime now = LocalDateTime.now();
        BookingStatus target = unpaid ? BookingStatus.CANCELLED : BookingStatus.REFUNDED;
        int rows = updateStatus(id, status.name(), target.name(), w -> w
                .set(Booking::getCancelTime, now)
                .set(Booking::getCancelReason, StringUtils.hasText(request.getReason())
                        ? request.getReason() : "用户取消"));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }
        if (paid) {
            refund(booking.getId());
        }
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.OWNER).get(0);
    }

    @Override
    @Transactional
    public BookingVO confirm(Long id) {
        Booking booking = requireOwner(id);
        if (!BookingStatus.PENDING_CONFIRM.name().equals(booking.getStatus())) {
            throw new BusinessException("当前订单状态不可确认");
        }
        int rows = updateStatus(id, BookingStatus.PENDING_CONFIRM.name(), BookingStatus.COMPLETED.name(),
                w -> w.set(Booking::getConfirmTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }
        providerProfileMapper.update(null, new LambdaUpdateWrapper<ProviderProfile>()
                .eq(ProviderProfile::getUserId, booking.getProviderId())
                .setSql("order_count = order_count + 1"));
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.OWNER).get(0);
    }

    @Override
    @Transactional
    public ReviewVO review(Long id, ReviewRequest request) {
        Booking booking = requireOwner(id);
        if (!BookingStatus.COMPLETED.name().equals(booking.getStatus())) {
            throw new BusinessException("服务完成后才能评价");
        }
        Long exists = reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getBookingId, id));
        if (exists > 0) {
            throw new BusinessException("该订单已评价");
        }
        Review review = new Review();
        review.setBookingId(id);
        review.setOwnerId(booking.getOwnerId());
        review.setProviderId(booking.getProviderId());
        review.setRating(request.getRating());
        review.setContent(request.getContent());
        review.setImages(request.getImages());
        review.setCreateTime(LocalDateTime.now());
        reviewMapper.insert(review);

        refreshProviderRating(booking.getProviderId());

        SysUser owner = sysUserMapper.selectById(booking.getOwnerId());
        Pet pet = petMapper.selectById(booking.getPetId());
        return toReviewVO(review, booking, owner, pet);
    }

    @Override
    public List<FeedingRecord> records(Long id) {
        Booking booking = bookingMapper.selectById(id);
        if (booking == null) {
            throw new BusinessException(404, "订单不存在");
        }
        Long uid = UserContext.userId();
        if (!booking.getOwnerId().equals(uid) && !booking.getProviderId().equals(uid)) {
            throw new BusinessException(403, "无权查看该订单");
        }
        return feedingRecordMapper.selectList(new LambdaQueryWrapper<FeedingRecord>()
                .eq(FeedingRecord::getBookingId, id)
                .orderByDesc(FeedingRecord::getRecordTime)
                .orderByDesc(FeedingRecord::getId));
    }

    @Override
    public PageResult<BookingVO> providerPage(BookingQuery query) {
        LambdaQueryWrapper<Booking> wrapper = baseQuery(query)
                .eq(Booking::getProviderId, UserContext.userId());
        Page<Booking> page = bookingMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(buildVOs(page.getRecords(), UserRole.PROVIDER),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public BookingVO providerDetail(Long id) {
        Booking booking = requireProvider(id);
        return buildVOs(List.of(booking), UserRole.PROVIDER).get(0);
    }

    @Override
    @Transactional
    public BookingVO accept(Long id) {
        Booking booking = requireProvider(id);
        if (!BookingStatus.PENDING_ACCEPT.name().equals(booking.getStatus())) {
            throw new BusinessException("当前订单状态不可接单");
        }
        int rows = updateStatus(id, BookingStatus.PENDING_ACCEPT.name(), BookingStatus.ACCEPTED.name(),
                w -> w.set(Booking::getAcceptTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException("订单已被处理，请刷新后重试");
        }
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.PROVIDER).get(0);
    }

    @Override
    @Transactional
    public BookingVO reject(Long id, CancelRequest request) {
        Booking booking = requireProvider(id);
        if (!BookingStatus.PENDING_ACCEPT.name().equals(booking.getStatus())) {
            throw new BusinessException("当前订单状态不可拒单");
        }
        String reason = "服务人员拒单" + (StringUtils.hasText(request.getReason()) ? "：" + request.getReason() : "");
        int rows = updateStatus(id, BookingStatus.PENDING_ACCEPT.name(), BookingStatus.REFUNDED.name(),
                w -> w.set(Booking::getCancelTime, LocalDateTime.now())
                        .set(Booking::getCancelReason, reason));
        if (rows == 0) {
            throw new BusinessException("订单已被处理，请刷新后重试");
        }
        refund(booking.getId());
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.PROVIDER).get(0);
    }

    @Override
    @Transactional
    public BookingVO checkin(Long id) {
        Booking booking = requireProvider(id);
        if (!BookingStatus.ACCEPTED.name().equals(booking.getStatus())) {
            throw new BusinessException("当前订单状态不可签到");
        }
        if (LocalDate.now().isBefore(booking.getStartDate())) {
            throw new BusinessException("服务尚未开始，无法签到");
        }
        int rows = updateStatus(id, BookingStatus.ACCEPTED.name(), BookingStatus.IN_SERVICE.name(),
                w -> w.set(Booking::getCheckinTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.PROVIDER).get(0);
    }

    @Override
    @Transactional
    public FeedingRecord addRecord(Long id, FeedingRecordRequest request) {
        Booking booking = requireProvider(id);
        if (!BookingStatus.IN_SERVICE.name().equals(booking.getStatus())) {
            throw new BusinessException("签到后才能添加喂养记录");
        }
        FeedingRecord record = new FeedingRecord();
        record.setBookingId(id);
        record.setProviderId(UserContext.userId());
        record.setRecordTime(request.getRecordTime() == null ? LocalDateTime.now() : request.getRecordTime());
        record.setContent(request.getContent());
        record.setFoodAmount(request.getFoodAmount());
        record.setWater(request.getWater());
        record.setPetStatus(request.getPetStatus());
        record.setWeight(request.getWeight());
        record.setPhotos(request.getPhotos());
        record.setCreateTime(LocalDateTime.now());
        feedingRecordMapper.insert(record);
        return record;
    }

    @Override
    @Transactional
    public BookingVO complete(Long id) {
        Booking booking = requireProvider(id);
        if (!BookingStatus.IN_SERVICE.name().equals(booking.getStatus())) {
            throw new BusinessException("当前订单状态不可完成");
        }
        Long recordCount = feedingRecordMapper.selectCount(new LambdaQueryWrapper<FeedingRecord>()
                .eq(FeedingRecord::getBookingId, id));
        if (recordCount == 0) {
            throw new BusinessException("请先添加至少一条喂养记录");
        }
        int rows = updateStatus(id, BookingStatus.IN_SERVICE.name(), BookingStatus.PENDING_CONFIRM.name(),
                w -> w.set(Booking::getCompleteTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.PROVIDER).get(0);
    }

    @Override
    public PageResult<ReviewVO> publicReviews(ReviewQuery query) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>().orderByDesc(Review::getId);
        if (query.getProviderId() != null) {
            wrapper.eq(Review::getProviderId, query.getProviderId());
        }
        if (query.getServiceItemId() != null) {
            List<Long> bookingIds = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                            .select(Booking::getId)
                            .eq(Booking::getServiceItemId, query.getServiceItemId()))
                    .stream().map(Booking::getId).toList();
            if (bookingIds.isEmpty()) {
                return PageResult.of(Collections.emptyList(), 0, query.getPage(), query.getSize());
            }
            wrapper.in(Review::getBookingId, bookingIds);
        }
        Page<Review> page = reviewMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<ReviewVO> records = toReviewVOs(page.getRecords());
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public PageResult<BookingVO> adminPage(AdminBookingQuery query) {
        Page<Booking> page = bookingMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()), adminQuery(query));
        return PageResult.of(buildVOs(page.getRecords(), UserRole.ADMIN),
                page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional
    public BookingVO adminCancel(Long id, CancelRequest request) {
        Booking booking = bookingMapper.selectById(id);
        if (booking == null) {
            throw new BusinessException(404, "订单不存在");
        }
        BookingStatus status = parseStatus(booking.getStatus());
        boolean unpaid = status == BookingStatus.PENDING_PAYMENT;
        boolean paid = status == BookingStatus.PENDING_ACCEPT || status == BookingStatus.ACCEPTED;
        if (!unpaid && !paid) {
            throw new BusinessException("当前订单状态不可由管理员取消");
        }
        LocalDateTime now = LocalDateTime.now();
        BookingStatus target = unpaid ? BookingStatus.CANCELLED : BookingStatus.REFUNDED;
        String reason = "管理员取消" + (StringUtils.hasText(request.getReason())
                ? "：" + request.getReason() : "");
        int rows = updateStatus(id, status.name(), target.name(),
                w -> w.set(Booking::getCancelTime, now).set(Booking::getCancelReason, reason));
        if (rows == 0) {
            throw new BusinessException("订单状态已变更，请刷新后重试");
        }
        if (paid) {
            refund(id);
        }
        return buildVOs(List.of(bookingMapper.selectById(id)), UserRole.ADMIN).get(0);
    }

    @Override
    public List<BookingVO> adminList(AdminBookingQuery query) {
        LambdaQueryWrapper<Booking> wrapper = adminQuery(query).last("LIMIT 20000");
        return buildVOs(bookingMapper.selectList(wrapper), UserRole.ADMIN);
    }

    private LambdaQueryWrapper<Booking> adminQuery(AdminBookingQuery query) {
        LambdaQueryWrapper<Booking> wrapper = new LambdaQueryWrapper<Booking>().orderByDesc(Booking::getId);
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq(Booking::getStatus, query.getStatus().trim());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.like(Booking::getOrderNo, query.getOrderNo().trim());
        }
        if (query.getOwnerId() != null) {
            wrapper.eq(Booking::getOwnerId, query.getOwnerId());
        }
        if (query.getProviderId() != null) {
            wrapper.eq(Booking::getProviderId, query.getProviderId());
        }
        if (StringUtils.hasText(query.getOwnerKeyword())) {
            String keyword = query.getOwnerKeyword().trim();
            List<Long> ownerIds = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                            .select(SysUser::getId)
                            .and(w -> w.like(SysUser::getEmail, keyword)
                                    .or().like(SysUser::getPhone, keyword)))
                    .stream().map(SysUser::getId).toList();
            if (ownerIds.isEmpty()) {
                wrapper.eq(Booking::getId, -1L);
            } else {
                wrapper.in(Booking::getOwnerId, ownerIds);
            }
        }
        try {
            if (StringUtils.hasText(query.getStartDate())) {
                wrapper.ge(Booking::getCreateTime, LocalDate.parse(query.getStartDate()).atStartOfDay());
            }
            if (StringUtils.hasText(query.getEndDate())) {
                wrapper.lt(Booking::getCreateTime,
                        LocalDate.parse(query.getEndDate()).plusDays(1).atStartOfDay());
            }
        } catch (Exception e) {
            throw new BusinessException("日期格式应为 yyyy-MM-dd");
        }
        return wrapper;
    }

    private LambdaQueryWrapper<Booking> baseQuery(BookingQuery query) {
        LambdaQueryWrapper<Booking> wrapper = new LambdaQueryWrapper<Booking>().orderByDesc(Booking::getId);
        if (StringUtils.hasText(query.getStatus())) {
            wrapper.eq(Booking::getStatus, query.getStatus().trim());
        }
        if (StringUtils.hasText(query.getOrderNo())) {
            wrapper.like(Booking::getOrderNo, query.getOrderNo().trim());
        }
        return wrapper;
    }

    private ServiceItem requireOnSale(Long serviceItemId) {
        ServiceItem item = serviceItemMapper.selectById(serviceItemId);
        if (item == null || !"ON".equals(item.getStatus())) {
            throw new BusinessException(404, "服务项目不存在或已下架");
        }
        return item;
    }

    private FeeResult calculateFee(ServiceItem item, LocalDate start, LocalDate end, Integer visitsPerDay) {
        if (start == null) {
            throw new BusinessException("请选择服务开始日期");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new BusinessException("服务开始日期不能早于今天");
        }
        ServiceType type = ServiceType.from(item.getType());
        int days;
        int visits = 1;
        BigDecimal base;
        String description;
        if (type == ServiceType.BOARDING) {
            if (end == null) {
                throw new BusinessException("寄养服务请选择离店日期");
            }
            if (end.isBefore(start)) {
                throw new BusinessException("离店日期不能早于入住日期");
            }
            days = (int) Math.max(1, ChronoUnit.DAYS.between(start, end));
            if (days > 60) {
                throw new BusinessException("单次寄养最长 60 天");
            }
            base = item.getPrice().multiply(BigDecimal.valueOf(days));
            description = "寄养 " + days + " 天 × " + item.getPrice().stripTrailingZeros().toPlainString() + " 元/天";
        } else {
            if (end == null) {
                throw new BusinessException("请选择服务结束日期");
            }
            if (end.isBefore(start)) {
                throw new BusinessException("结束日期不能早于开始日期");
            }
            days = (int) ChronoUnit.DAYS.between(start, end) + 1;
            if (days > 60) {
                throw new BusinessException("单次预约最长 60 天");
            }
            visits = visitsPerDay == null ? 1 : visitsPerDay;
            if (visits < 1) {
                visits = 1;
            }
            base = item.getPrice().multiply(BigDecimal.valueOf((long) days * visits));
            description = type.getDescription() + " " + days + " 天 × " + visits + " 次/天 × "
                    + item.getPrice().stripTrailingZeros().toPlainString() + " 元/次";
        }
        base = base.setScale(2, RoundingMode.HALF_UP);
        BigDecimal feeRate = appProperties.getOrder().getServiceFeeRate();
        BigDecimal serviceFee = base.multiply(feeRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = base.add(serviceFee);
        return new FeeResult(days, visits, base, serviceFee, feeRate, total, description);
    }

    private Booking requireOwner(Long id) {
        Booking booking = bookingMapper.selectById(id);
        if (booking == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!booking.getOwnerId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权操作该订单");
        }
        return booking;
    }

    private Booking requireProvider(Long id) {
        Booking booking = bookingMapper.selectById(id);
        if (booking == null) {
            throw new BusinessException(404, "订单不存在");
        }
        if (!booking.getProviderId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权操作该订单");
        }
        return booking;
    }

    private int updateStatus(Long id, String from, String to,
                             java.util.function.Consumer<LambdaUpdateWrapper<Booking>> extra) {
        LambdaUpdateWrapper<Booking> wrapper = new LambdaUpdateWrapper<Booking>()
                .eq(Booking::getId, id)
                .eq(Booking::getStatus, from)
                .set(Booking::getStatus, to);
        extra.accept(wrapper);
        return bookingMapper.update(null, wrapper);
    }

    private void refund(Long bookingId) {
        paymentRecordMapper.update(null, new LambdaUpdateWrapper<PaymentRecord>()
                .eq(PaymentRecord::getBookingId, bookingId)
                .eq(PaymentRecord::getStatus, "SUCCESS")
                .set(PaymentRecord::getStatus, "REFUNDED")
                .set(PaymentRecord::getRefundTime, LocalDateTime.now()));
    }

    private void refreshProviderRating(Long providerId) {
        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getProviderId, providerId));
        if (reviews.isEmpty()) {
            return;
        }
        double avg = reviews.stream().mapToInt(Review::getRating).average().orElse(5.0);
        providerProfileMapper.update(null, new LambdaUpdateWrapper<ProviderProfile>()
                .eq(ProviderProfile::getUserId, providerId)
                .set(ProviderProfile::getRatingAvg, BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP))
                .set(ProviderProfile::getRatingCount, reviews.size()));
    }

    private List<BookingVO> buildVOs(List<Booking> bookings, UserRole viewer) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = bookings.stream()
                .flatMap(b -> java.util.stream.Stream.of(b.getOwnerId(), b.getProviderId()))
                .collect(Collectors.toSet());
        Map<Long, SysUser> users = sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        Set<Long> petIds = bookings.stream().map(Booking::getPetId).collect(Collectors.toSet());
        Map<Long, Pet> pets = petMapper.selectBatchIds(petIds).stream()
                .collect(Collectors.toMap(Pet::getId, Function.identity()));

        Set<Long> venueIds = bookings.stream().map(Booking::getVenueId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, Venue> venues = venueIds.isEmpty() ? Collections.emptyMap()
                : venueMapper.selectBatchIds(venueIds).stream()
                .collect(Collectors.toMap(Venue::getId, Function.identity()));

        Set<Long> bookingIds = bookings.stream().map(Booking::getId).collect(Collectors.toSet());
        Map<Long, Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                        .in(Review::getBookingId, bookingIds)).stream()
                .collect(Collectors.toMap(Review::getBookingId, Function.identity()));

        List<BookingVO> result = new ArrayList<>(bookings.size());
        for (Booking b : bookings) {
            BookingVO vo = new BookingVO();
            vo.setId(b.getId());
            vo.setOrderNo(b.getOrderNo());
            vo.setStatus(b.getStatus());
            vo.setStatusText(statusText(b.getStatus()));
            vo.setServiceType(b.getServiceType());
            vo.setServiceTypeText(serviceTypeText(b.getServiceType()));
            vo.setServiceName(b.getServiceName());
            vo.setOwnerId(b.getOwnerId());
            vo.setProviderId(b.getProviderId());
            vo.setVenueId(b.getVenueId());
            vo.setServiceItemId(b.getServiceItemId());
            vo.setPetId(b.getPetId());
            vo.setStartDate(b.getStartDate());
            vo.setEndDate(b.getEndDate());
            vo.setDays(b.getDays());
            vo.setVisitsPerDay(b.getVisitsPerDay());
            vo.setTimeSlot(b.getTimeSlot());
            vo.setUnitPrice(b.getUnitPrice());
            vo.setBaseAmount(b.getBaseAmount());
            vo.setServiceFee(b.getServiceFee());
            vo.setTotalAmount(b.getTotalAmount());
            vo.setRemark(b.getRemark());
            vo.setPayChannel(b.getPayChannel());
            vo.setPaidTime(b.getPaidTime());
            vo.setAcceptTime(b.getAcceptTime());
            vo.setCheckinTime(b.getCheckinTime());
            vo.setCompleteTime(b.getCompleteTime());
            vo.setConfirmTime(b.getConfirmTime());
            vo.setCancelTime(b.getCancelTime());
            vo.setCancelReason(b.getCancelReason());
            vo.setCreateTime(b.getCreateTime());

            SysUser owner = users.get(b.getOwnerId());
            SysUser provider = users.get(b.getProviderId());
            if (owner != null) {
                vo.setOwnerName(owner.getNickname());
                vo.setOwnerEmail(owner.getEmail());
                vo.setOwnerPhone(owner.getPhone());
            }
            if (provider != null) {
                vo.setProviderName(provider.getNickname());
                vo.setProviderEmail(provider.getEmail());
                vo.setProviderPhone(provider.getPhone());
            }
            Pet pet = pets.get(b.getPetId());
            if (pet != null) {
                vo.setPetName(pet.getName());
            }
            Venue venue = venues.get(b.getVenueId());
            if (venue != null) {
                vo.setVenueName(venue.getName());
                vo.setVenueAddress(venue.getAddress());
            }
            Review review = reviews.get(b.getId());
            vo.setReviewed(review != null);
            if (review != null) {
                vo.setMyRating(review.getRating());
            }
            vo.setActions(buildActions(b, viewer, review != null));
            result.add(vo);
        }
        return result;
    }

    private List<String> buildActions(Booking b, UserRole viewer, boolean reviewed) {
        List<String> actions = new ArrayList<>();
        String status = b.getStatus();
        if (viewer == UserRole.OWNER) {
            switch (status) {
                case "PENDING_PAYMENT" -> {
                    actions.add("PAY");
                    actions.add("CANCEL");
                }
                case "PENDING_ACCEPT" -> actions.add("CANCEL");
                case "ACCEPTED" -> actions.add("CANCEL");
                case "IN_SERVICE" -> actions.add("VIEW_RECORDS");
                case "PENDING_CONFIRM" -> {
                    actions.add("CONFIRM");
                    actions.add("VIEW_RECORDS");
                }
                case "COMPLETED" -> {
                    actions.add("VIEW_RECORDS");
                    if (!reviewed) {
                        actions.add("REVIEW");
                    }
                }
                default -> {
                }
            }
        } else if (viewer == UserRole.PROVIDER) {
            switch (status) {
                case "PENDING_ACCEPT" -> {
                    actions.add("ACCEPT");
                    actions.add("REJECT");
                }
                case "ACCEPTED" -> actions.add("CHECKIN");
                case "IN_SERVICE" -> {
                    actions.add("ADD_RECORD");
                    actions.add("COMPLETE");
                }
                case "COMPLETED" -> actions.add("VIEW_RECORDS");
                default -> {
                }
            }
        } else {
            actions.add("VIEW");
            if ("PENDING_PAYMENT".equals(status) || "PENDING_ACCEPT".equals(status) || "ACCEPTED".equals(status)) {
                actions.add("CANCEL");
            }
        }
        return actions;
    }

    private List<ReviewVO> toReviewVOs(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return List.of();
        }
        Set<Long> bookingIds = reviews.stream().map(Review::getBookingId).collect(Collectors.toSet());
        Map<Long, Booking> bookings = bookingMapper.selectBatchIds(bookingIds).stream()
                .collect(Collectors.toMap(Booking::getId, Function.identity()));
        Set<Long> ownerIds = reviews.stream().map(Review::getOwnerId).collect(Collectors.toSet());
        Map<Long, SysUser> owners = sysUserMapper.selectBatchIds(ownerIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        Set<Long> petIds = bookings.values().stream().map(Booking::getPetId).collect(Collectors.toSet());
        Map<Long, Pet> pets = petIds.isEmpty() ? Collections.emptyMap()
                : petMapper.selectBatchIds(petIds).stream()
                .collect(Collectors.toMap(Pet::getId, Function.identity()));

        List<ReviewVO> result = new ArrayList<>(reviews.size());
        for (Review review : reviews) {
            Booking booking = bookings.get(review.getBookingId());
            Pet pet = booking == null ? null : pets.get(booking.getPetId());
            result.add(toReviewVO(review, booking, owners.get(review.getOwnerId()), pet));
        }
        return result;
    }

    private ReviewVO toReviewVO(Review review, Booking booking, SysUser owner, Pet pet) {
        ReviewVO vo = new ReviewVO();
        vo.setId(review.getId());
        vo.setBookingId(review.getBookingId());
        vo.setOwnerId(review.getOwnerId());
        vo.setRating(review.getRating());
        vo.setContent(review.getContent());
        vo.setImages(review.getImages());
        vo.setReply(review.getReply());
        vo.setReplyTime(review.getReplyTime());
        vo.setCreateTime(review.getCreateTime());
        if (owner != null) {
            vo.setOwnerName(owner.getNickname());
            vo.setOwnerAvatar(owner.getAvatar());
        }
        if (booking != null) {
            vo.setOrderNo(booking.getOrderNo());
            vo.setServiceName(booking.getServiceName());
        }
        if (pet != null) {
            vo.setPetName(pet.getName());
        }
        return vo;
    }

    private BookingStatus parseStatus(String status) {
        try {
            return BookingStatus.valueOf(status);
        } catch (Exception e) {
            throw new BusinessException("未知订单状态：" + status);
        }
    }

    private String statusText(String status) {
        try {
            return BookingStatus.valueOf(status).getDescription();
        } catch (Exception e) {
            return status;
        }
    }

    private String serviceTypeText(String type) {
        try {
            return ServiceType.from(type).getDescription();
        } catch (Exception e) {
            return type;
        }
    }

    private String genOrderNo() {
        return "PS" + LocalDateTime.now().format(ORDER_NO_FORMAT) + String.format("%06d", (int) (Math.random() * 1_000_000));
    }

    private record FeeResult(int days, int visitsPerDay, BigDecimal baseAmount, BigDecimal serviceFee,
                             BigDecimal feeRate, BigDecimal totalAmount, String description) {
    }
}
