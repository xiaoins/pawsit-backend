package com.pawsit.config;

import com.pawsit.common.enums.AuditStatus;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.common.enums.UserRole;
import com.pawsit.entity.Booking;
import com.pawsit.entity.FeedingRecord;
import com.pawsit.entity.Pet;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.Review;
import com.pawsit.entity.ServiceItem;
import com.pawsit.entity.SysUser;
import com.pawsit.entity.Venue;
import com.pawsit.mapper.BookingMapper;
import com.pawsit.mapper.FeedingRecordMapper;
import com.pawsit.mapper.PetMapper;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.ReviewMapper;
import com.pawsit.mapper.ServiceItemMapper;
import com.pawsit.mapper.SysUserMapper;
import com.pawsit.mapper.VenueMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 首次启动初始化演示数据（幂等：已有用户则跳过）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final String DEFAULT_PASSWORD = "123456";

    private final AppProperties appProperties;
    private final SysUserMapper sysUserMapper;
    private final ProviderProfileMapper providerProfileMapper;
    private final VenueMapper venueMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final PetMapper petMapper;
    private final BookingMapper bookingMapper;
    private final FeedingRecordMapper feedingRecordMapper;
    private final ReviewMapper reviewMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!appProperties.getSeed().isEnabled()) {
            return;
        }
        if (sysUserMapper.selectCount(null) > 0) {
            log.info("检测到已有用户数据，跳过演示数据初始化");
            return;
        }
        log.info("开始初始化演示数据，默认密码：{}", DEFAULT_PASSWORD);

        SysUser admin = createUser("admin@pawsit.cn", "13800000000", "平台管理员", UserRole.ADMIN);
        SysUser owner = createUser("owner@pawsit.cn", "13800000002", "豆豆妈", UserRole.OWNER);
        SysUser provider1 = createUser("sitter1@pawsit.cn", "13900000001", "林阿姨", UserRole.PROVIDER);
        SysUser provider2 = createUser("sitter2@pawsit.cn", "13900000002", "王师傅", UserRole.PROVIDER);

        createProfile(provider1.getId(), "林慧", "310101199001011234", 5,
                "家里有独立宠物房，全职在家照顾毛孩子，擅长照顾小型犬与老年犬。",
                "上海市浦东新区", new BigDecimal("5.0"), 1, 1);
        createProfile(provider2.getId(), "王建国", "310104198512124321", 3,
                "持证宠物护理师，提供上门喂养与遛狗服务，覆盖徐汇、长宁。",
                "上海市徐汇区", new BigDecimal("5.0"), 0, 0);

        Venue home = createVenue(provider1.getId(), "林阿姨家庭寄养", "上海",
                "浦东新区张江镇碧波路 88 号", "自家住宅改造的宠物寄养空间，每天遛弯两次，早晚各发一次视频。",
                "空调,24小时监控,独立房间,每日遛弯", 4);
        Venue shop = createVenue(provider2.getId(), "安心宠物之家", "上海",
                "徐汇区田林路 120 号", "社区宠物店，提供标准间寄养，邻近徐家汇商圈，支持接送。",
                "空调,监控,消毒柜,可接送", 8);

        ServiceItem boarding = createService(provider1.getId(), home.getId(), "BOARDING", "家庭式寄养",
                "像在家里一样照顾，每日两次遛弯、一次视频反馈，可喂自备粮食。",
                new BigDecimal("68.00"), "DAY", 60, 2);
        createService(provider1.getId(), null, "HOME_FEEDING", "上门喂养",
                "每天上门喂食换水、铲屎、陪玩 30 分钟，全程拍照记录。",
                new BigDecimal("45.00"), "次", 30, 2);
        createService(provider1.getId(), null, "DOG_WALK", "小区遛狗",
                "30 分钟小区内遛狗，适合临时出差的主人。",
                new BigDecimal("35.00"), "次", 30, 1);
        createService(provider2.getId(), shop.getId(), "BOARDING", "标准间寄养",
                "独立标准间，含每日清洁与两次户外活动。",
                new BigDecimal("88.00"), "DAY", 60, 1);
        createService(provider2.getId(), null, "HOME_FEEDING", "上门喂养（徐汇）",
                "徐汇、长宁区域上门喂养，可顺带浇花、取快递。",
                new BigDecimal("55.00"), "次", 30, 3);

        Pet dog = createPet(owner.getId(), "豆豆", "DOG", "柯基", "MALE", new BigDecimal("12.50"),
                "2025-03 狂犬疫苗", "怕生，出门需牵绳，喜欢球。");
        createPet(owner.getId(), "奶油", "CAT", "英国短毛猫", "FEMALE", new BigDecimal("4.20"),
                "2025-01 三联疫苗", "胆小，喂食时动作轻一点。");

        createDemoOrder(owner.getId(), provider1.getId(), home.getId(), boarding.getId(), dog.getId());
        log.info("演示数据初始化完成");
    }

    private SysUser createUser(String email, String phone, String nickname, UserRole role) {
        SysUser user = new SysUser();
        user.setEmail(email);
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setNickname(nickname);
        user.setRole(role.name());
        user.setStatus(1);
        sysUserMapper.insert(user);
        return user;
    }

    private void createProfile(Long userId, String realName, String idCard, int experienceYears,
                               String intro, String serviceArea, BigDecimal rating, int ratingCount, int orderCount) {
        ProviderProfile profile = new ProviderProfile();
        profile.setUserId(userId);
        profile.setRealName(realName);
        profile.setIdCard(idCard);
        profile.setExperienceYears(experienceYears);
        profile.setIntro(intro);
        profile.setServiceArea(serviceArea);
        profile.setAuditStatus(AuditStatus.APPROVED.name());
        profile.setRatingAvg(rating);
        profile.setRatingCount(ratingCount);
        profile.setOrderCount(orderCount);
        providerProfileMapper.insert(profile);
    }

    private Venue createVenue(Long providerId, String name, String city, String address,
                              String description, String facilities, int capacity) {
        Venue venue = new Venue();
        venue.setProviderId(providerId);
        venue.setName(name);
        venue.setCity(city);
        venue.setAddress(address);
        venue.setDescription(description);
        venue.setFacilities(facilities);
        venue.setCapacity(capacity);
        venue.setStatus("OPEN");
        venueMapper.insert(venue);
        return venue;
    }

    private ServiceItem createService(Long providerId, Long venueId, String type, String name, String description,
                                      BigDecimal price, String unit, int durationMinutes, int maxPets) {
        ServiceItem item = new ServiceItem();
        item.setProviderId(providerId);
        item.setVenueId(venueId);
        item.setType(type);
        item.setName(name);
        item.setDescription(description);
        item.setPrice(price);
        item.setUnit(unit);
        item.setDurationMinutes(durationMinutes);
        item.setMaxPets(maxPets);
        item.setStatus("ON");
        serviceItemMapper.insert(item);
        return item;
    }

    private Pet createPet(Long ownerId, String name, String species, String breed, String gender,
                          BigDecimal weight, String vaccine, String remark) {
        Pet pet = new Pet();
        pet.setOwnerId(ownerId);
        pet.setName(name);
        pet.setSpecies(species);
        pet.setBreed(breed);
        pet.setGender(gender);
        pet.setWeight(weight);
        pet.setSterilized(1);
        pet.setVaccineInfo(vaccine);
        pet.setRemark(remark);
        petMapper.insert(pet);
        return pet;
    }

    private void createDemoOrder(Long ownerId, Long providerId, Long venueId, Long serviceItemId, Long petId) {
        LocalDateTime now = LocalDateTime.now();
        Booking booking = new Booking();
        booking.setOrderNo("PS" + now.minusDays(6).format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + "000001");
        booking.setOwnerId(ownerId);
        booking.setProviderId(providerId);
        booking.setVenueId(venueId);
        booking.setServiceItemId(serviceItemId);
        booking.setPetId(petId);
        booking.setServiceType("BOARDING");
        booking.setServiceName("家庭式寄养");
        booking.setStartDate(LocalDate.now().minusDays(5));
        booking.setEndDate(LocalDate.now().minusDays(2));
        booking.setDays(3);
        booking.setVisitsPerDay(1);
        booking.setUnitPrice(new BigDecimal("68.00"));
        booking.setBaseAmount(new BigDecimal("204.00"));
        booking.setServiceFee(new BigDecimal("10.20"));
        booking.setTotalAmount(new BigDecimal("214.20"));
        booking.setStatus(BookingStatus.COMPLETED.name());
        booking.setRemark("出差三天，豆豆有点怕生，麻烦多拍点照片。");
        booking.setPayChannel("WECHAT");
        booking.setCreateTime(now.minusDays(6));
        booking.setUpdateTime(now.minusDays(1));
        booking.setPaidTime(now.minusDays(6).plusMinutes(5));
        booking.setAcceptTime(now.minusDays(6).plusMinutes(20));
        booking.setCheckinTime(now.minusDays(5).plusHours(9));
        booking.setCompleteTime(now.minusDays(2).plusHours(18));
        booking.setConfirmTime(now.minusDays(1));
        bookingMapper.insert(booking);

        FeedingRecord r1 = new FeedingRecord();
        r1.setBookingId(booking.getId());
        r1.setProviderId(providerId);
        r1.setRecordTime(now.minusDays(5).plusHours(10));
        r1.setContent("早上遛弯 30 分钟，回来吃了半碗狗粮，喝水正常。");
        r1.setFoodAmount("120g");
        r1.setWater("正常");
        r1.setPetStatus("精神很好，有点想家");
        r1.setWeight(new BigDecimal("12.50"));
        r1.setCreateTime(now.minusDays(5).plusHours(10));
        feedingRecordMapper.insert(r1);

        FeedingRecord r2 = new FeedingRecord();
        r2.setBookingId(booking.getId());
        r2.setProviderId(providerId);
        r2.setRecordTime(now.minusDays(3).plusHours(18));
        r2.setContent("傍晚遛弯，已经和我熟悉了，会主动要零食。");
        r2.setFoodAmount("120g + 零食");
        r2.setWater("正常");
        r2.setPetStatus("活泼，排便正常");
        r2.setWeight(new BigDecimal("12.60"));
        r2.setCreateTime(now.minusDays(3).plusHours(18));
        feedingRecordMapper.insert(r2);

        Review review = new Review();
        review.setBookingId(booking.getId());
        review.setOwnerId(ownerId);
        review.setProviderId(providerId);
        review.setRating(5);
        review.setContent("林阿姨照顾得很细心，每天都发视频，回来豆豆状态很好。");
        review.setCreateTime(now.minusDays(1).plusHours(2));
        reviewMapper.insert(review);
    }
}
