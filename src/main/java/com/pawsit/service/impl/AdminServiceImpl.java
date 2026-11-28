package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.UserContext;
import com.pawsit.common.enums.AuditStatus;
import com.pawsit.common.enums.BookingStatus;
import com.pawsit.common.enums.UserRole;
import com.pawsit.dto.admin.AdminBookingQuery;
import com.pawsit.dto.admin.AdminUserCreateRequest;
import com.pawsit.dto.admin.AdminUserQuery;
import com.pawsit.dto.admin.AdminUserUpdateRequest;
import com.pawsit.dto.admin.AdminUserVO;
import com.pawsit.dto.admin.StatisticsVO;
import com.pawsit.dto.booking.BookingVO;
import com.pawsit.entity.Booking;
import com.pawsit.entity.ProviderProfile;
import com.pawsit.entity.SysUser;
import com.pawsit.mapper.BookingMapper;
import com.pawsit.mapper.PetMapper;
import com.pawsit.mapper.ProviderProfileMapper;
import com.pawsit.mapper.ServiceItemMapper;
import com.pawsit.mapper.SysUserMapper;
import com.pawsit.mapper.VenueMapper;
import com.pawsit.service.AdminService;
import com.pawsit.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysUserMapper sysUserMapper;
    private final ProviderProfileMapper providerProfileMapper;
    private final BookingMapper bookingMapper;
    private final PetMapper petMapper;
    private final VenueMapper venueMapper;
    private final ServiceItemMapper serviceItemMapper;
    private final PasswordEncoder passwordEncoder;
    private final BookingService bookingService;

    @Override
    public PageResult<AdminUserVO> users(AdminUserQuery query) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getId);
        if (StringUtils.hasText(query.getRole())) {
            wrapper.eq(SysUser::getRole, query.getRole().trim());
        }
        if (query.getStatus() != null) {
            wrapper.eq(SysUser::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(SysUser::getEmail, keyword)
                    .or().like(SysUser::getPhone, keyword)
                    .or().like(SysUser::getNickname, keyword));
        }
        Page<SysUser> page = sysUserMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Long> providerIds = page.getRecords().stream()
                .filter(u -> UserRole.PROVIDER.name().equals(u.getRole()))
                .map(SysUser::getId).toList();
        Map<Long, ProviderProfile> profiles = providerIds.isEmpty() ? Map.of()
                : providerProfileMapper.selectList(new LambdaQueryWrapper<ProviderProfile>()
                        .in(ProviderProfile::getUserId, providerIds)).stream()
                .collect(Collectors.toMap(ProviderProfile::getUserId, Function.identity()));

        List<AdminUserVO> records = page.getRecords().stream().map(user -> {
            AdminUserVO vo = new AdminUserVO();
            vo.setId(user.getId());
            vo.setEmail(user.getEmail());
            vo.setPhone(user.getPhone());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
            vo.setRole(user.getRole());
            vo.setRoleText(roleText(user.getRole()));
            vo.setStatus(user.getStatus());
            vo.setCreateTime(user.getCreateTime());
            ProviderProfile profile = profiles.get(user.getId());
            if (profile != null) {
                vo.setProviderAuditStatus(profile.getAuditStatus());
                vo.setRatingAvg(profile.getRatingAvg());
                vo.setProviderOrderCount(profile.getOrderCount());
            }
            return vo;
        }).toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    @Transactional
    public AdminUserVO createUser(AdminUserCreateRequest request) {
        String account = normalize(request.getAccount());
        boolean email = account.contains("@");
        SysUser exist = email
                ? sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, account))
                : sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getPhone, account));
        if (exist != null) {
            throw new BusinessException("该手机号/邮箱已存在");
        }
        UserRole role = UserRole.from(request.getRole());
        SysUser user = new SysUser();
        if (email) {
            user.setEmail(account);
        } else {
            user.setPhone(account);
        }
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname())
                ? request.getNickname() : defaultNickname(account));
        user.setRole(role.name());
        user.setStatus(1);
        sysUserMapper.insert(user);
        if (role == UserRole.PROVIDER) {
            ProviderProfile profile = new ProviderProfile();
            profile.setUserId(user.getId());
            profile.setExperienceYears(0);
            profile.setAuditStatus(AuditStatus.APPROVED.name());
            profile.setRatingAvg(new BigDecimal("5.0"));
            profile.setRatingCount(0);
            profile.setOrderCount(0);
            providerProfileMapper.insert(profile);
        }
        return toAdminUserVO(user);
    }

    @Override
    public AdminUserVO updateUser(Long userId, AdminUserUpdateRequest request) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (StringUtils.hasText(request.getEmail())) {
            String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
            Long conflict = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getEmail, email).ne(SysUser::getId, userId));
            if (conflict > 0) {
                throw new BusinessException("该邮箱已被其他用户使用");
            }
            user.setEmail(email);
        }
        if (StringUtils.hasText(request.getPhone())) {
            String phone = request.getPhone().trim();
            Long conflict = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getPhone, phone).ne(SysUser::getId, userId));
            if (conflict > 0) {
                throw new BusinessException("该手机号已被其他用户使用");
            }
            user.setPhone(phone);
        }
        if (StringUtils.hasText(request.getNickname())) {
            user.setNickname(request.getNickname());
        }
        sysUserMapper.updateById(user);
        return toAdminUserVO(user);
    }

    @Override
    @Transactional
    public void deleteUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (UserRole.ADMIN.name().equals(user.getRole())) {
            throw new BusinessException("不能删除管理员账号");
        }
        if (userId.equals(UserContext.userId())) {
            throw new BusinessException("不能删除自己的账号");
        }
        if (UserRole.PROVIDER.name().equals(user.getRole())) {
            long venues = venueMapper.selectCount(new LambdaQueryWrapper<com.pawsit.entity.Venue>()
                    .eq(com.pawsit.entity.Venue::getProviderId, userId));
            long services = serviceItemMapper.selectCount(new LambdaQueryWrapper<com.pawsit.entity.ServiceItem>()
                    .eq(com.pawsit.entity.ServiceItem::getProviderId, userId));
            long bookings = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getProviderId, userId));
            if (venues > 0 || services > 0 || bookings > 0) {
                throw new BusinessException("该服务人员存在场所/服务/订单数据，请先处理关联数据或改为禁用");
            }
            providerProfileMapper.delete(new LambdaQueryWrapper<ProviderProfile>()
                    .eq(ProviderProfile::getUserId, userId));
        } else {
            long pets = petMapper.selectCount(new LambdaQueryWrapper<com.pawsit.entity.Pet>()
                    .eq(com.pawsit.entity.Pet::getOwnerId, userId));
            long bookings = bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getOwnerId, userId));
            if (pets > 0 || bookings > 0) {
                throw new BusinessException("该用户存在宠物或订单数据，请先处理关联数据或改为禁用");
            }
        }
        sysUserMapper.deleteById(userId);
    }

    private AdminUserVO toAdminUserVO(SysUser user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setRoleText(roleText(user.getRole()));
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        ProviderProfile profile = providerProfileMapper.selectOne(new LambdaQueryWrapper<ProviderProfile>()
                .eq(ProviderProfile::getUserId, user.getId()));
        if (profile != null) {
            vo.setProviderAuditStatus(profile.getAuditStatus());
            vo.setRatingAvg(profile.getRatingAvg());
            vo.setProviderOrderCount(profile.getOrderCount());
        }
        return vo;
    }

    private String normalize(String account) {
        String value = account == null ? "" : account.trim();
        return value.contains("@") ? value.toLowerCase(Locale.ROOT) : value;
    }

    private String defaultNickname(String account) {
        if (account.contains("@")) {
            String prefix = account.substring(0, account.indexOf('@'));
            return prefix.length() > 30 ? prefix.substring(0, 30) : prefix;
        }
        return "用户" + account.substring(Math.max(0, account.length() - 4));
    }

    @Override
    public void updateUserStatus(Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能是 0 或 1");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (UserRole.ADMIN.name().equals(user.getRole())) {
            throw new BusinessException("不能修改管理员账号状态");
        }
        if (userId.equals(UserContext.userId())) {
            throw new BusinessException("不能修改自己的账号状态");
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
    }

    @Override
    public StatisticsVO statistics() {
        StatisticsVO vo = new StatisticsVO();
        vo.setUserCount(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .ne(SysUser::getRole, UserRole.ADMIN.name())));
        vo.setOwnerCount(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, UserRole.OWNER.name())));
        vo.setProviderCount(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, UserRole.PROVIDER.name())));
        vo.setOrderCount(bookingMapper.selectCount(null));
        vo.setTodayOrderCount(bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .ge(Booking::getCreateTime, LocalDate.now().atStartOfDay())));
        vo.setCompletedOrderCount(bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getStatus, BookingStatus.COMPLETED.name())));
        vo.setPendingAuditCount(providerProfileMapper.selectCount(new LambdaQueryWrapper<ProviderProfile>()
                .eq(ProviderProfile::getAuditStatus, AuditStatus.PENDING.name())));
        BigDecimal gmv = bookingMapper.sumEffectiveAmount();
        vo.setGmv(gmv == null ? BigDecimal.ZERO : gmv);

        Map<String, Long> distribution = new LinkedHashMap<>();
        for (BookingStatus status : BookingStatus.values()) {
            distribution.put(status.name(), bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                    .eq(Booking::getStatus, status.name())));
        }
        vo.setStatusDistribution(distribution);
        return vo;
    }

    @Override
    public byte[] exportBookings(AdminBookingQuery query) {
        List<BookingVO> rows = bookingService.adminList(query);
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("订单数据");
            sheet.createFreezePane(0, 1);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            String[] headers = {"订单号", "订单状态", "服务类型", "服务名称", "宠物名称", "宠物主人", "主人手机号", "主人邮箱",
                    "服务人员", "服务人员手机号", "服务人员邮箱", "服务日期", "天数", "每日次数", "时间段", "单价(元)",
                    "基础金额(元)", "服务费(元)", "订单总额(元)", "支付渠道", "下单时间", "完成时间", "备注"};
            int[] widths = {22, 12, 12, 22, 12, 14, 15, 24, 14, 17, 24, 24, 8, 10, 14, 10, 14, 12, 14, 12, 20, 20, 30};

            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(22);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, widths[i] * 256);
            }

            int rowIndex = 1;
            for (BookingVO b : rows) {
                Row row = sheet.createRow(rowIndex++);
                int c = 0;
                row.createCell(c++).setCellValue(nvl(b.getOrderNo()));
                row.createCell(c++).setCellValue(nvl(b.getStatusText()));
                row.createCell(c++).setCellValue(nvl(b.getServiceTypeText()));
                row.createCell(c++).setCellValue(nvl(b.getServiceName()));
                row.createCell(c++).setCellValue(nvl(b.getPetName()));
                row.createCell(c++).setCellValue(nvl(b.getOwnerName()));
                row.createCell(c++).setCellValue(nvl(b.getOwnerPhone()));
                row.createCell(c++).setCellValue(nvl(b.getOwnerEmail()));
                row.createCell(c++).setCellValue(nvl(b.getProviderName()));
                row.createCell(c++).setCellValue(nvl(b.getProviderPhone()));
                row.createCell(c++).setCellValue(nvl(b.getProviderEmail()));
                row.createCell(c++).setCellValue(dateRange(b));
                row.createCell(c++).setCellValue(b.getDays() == null ? 0 : b.getDays());
                row.createCell(c++).setCellValue(b.getVisitsPerDay() == null ? 0 : b.getVisitsPerDay());
                row.createCell(c++).setCellValue(nvl(b.getTimeSlot()));
                row.createCell(c++).setCellValue(b.getUnitPrice() == null ? 0 : b.getUnitPrice().doubleValue());
                row.createCell(c++).setCellValue(b.getBaseAmount() == null ? 0 : b.getBaseAmount().doubleValue());
                row.createCell(c++).setCellValue(b.getServiceFee() == null ? 0 : b.getServiceFee().doubleValue());
                row.createCell(c++).setCellValue(b.getTotalAmount() == null ? 0 : b.getTotalAmount().doubleValue());
                row.createCell(c++).setCellValue(channelText(b.getPayChannel()));
                row.createCell(c++).setCellValue(format(b.getCreateTime()));
                row.createCell(c++).setCellValue(format(b.getCompleteTime()));
                row.createCell(c++).setCellValue(nvl(b.getRemark()));
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("导出订单失败：" + e.getMessage());
        }
    }

    private String dateRange(BookingVO b) {
        if (b.getStartDate() == null) {
            return "";
        }
        if (b.getEndDate() == null) {
            return b.getStartDate().toString();
        }
        return b.getStartDate() + " ~ " + b.getEndDate();
    }

    private String channelText(String channel) {
        if (!StringUtils.hasText(channel)) {
            return "";
        }
        return switch (channel) {
            case "WECHAT" -> "微信支付";
            case "ALIPAY" -> "支付宝";
            default -> "模拟支付";
        };
    }

    private String format(LocalDateTime time) {
        return time == null ? "" : time.format(DATE_TIME);
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }

    private String roleText(String role) {
        try {
            return UserRole.from(role).getDescription();
        } catch (Exception e) {
            return role;
        }
    }
}
