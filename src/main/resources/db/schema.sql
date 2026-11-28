-- PawSit 社区宠物寄养与上门喂养预约平台
-- 表结构（幂等，可随应用启动重复执行）

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    email       VARCHAR(120) DEFAULT NULL COMMENT '邮箱（登录账号）',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号（登录账号）',
    password    VARCHAR(100) DEFAULT NULL COMMENT 'BCrypt 密码',
    nickname    VARCHAR(50)  NOT NULL DEFAULT '' COMMENT '昵称',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    role        VARCHAR(20)  NOT NULL DEFAULT 'OWNER' COMMENT '角色 OWNER/PROVIDER/ADMIN',
    wx_openid   VARCHAR(64)  DEFAULT NULL COMMENT '微信 openid（模拟）',
    ali_openid  VARCHAR(64)  DEFAULT NULL COMMENT '支付宝 openid（模拟）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_email (email),
    UNIQUE KEY uk_phone (phone),
    KEY idx_wx_openid (wx_openid),
    KEY idx_ali_openid (ali_openid)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

CREATE TABLE IF NOT EXISTS verification_code (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    channel     VARCHAR(10)  NOT NULL COMMENT 'EMAIL/PHONE',
    target      VARCHAR(120) NOT NULL COMMENT '邮箱或手机号',
    code        VARCHAR(10)  NOT NULL COMMENT '验证码',
    scene       VARCHAR(20)  NOT NULL COMMENT 'REGISTER/LOGIN/RESET',
    expire_time DATETIME     NOT NULL COMMENT '过期时间',
    used        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已使用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_target_scene (channel, target, scene)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='验证码表（邮箱/手机）';

CREATE TABLE IF NOT EXISTS provider_profile (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL COMMENT '用户ID',
    real_name       VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
    id_card         VARCHAR(30)  DEFAULT NULL COMMENT '身份证号',
    experience_years INT         NOT NULL DEFAULT 0 COMMENT '从业年限',
    intro           VARCHAR(1000) DEFAULT NULL COMMENT '个人介绍',
    certifications  VARCHAR(500) DEFAULT NULL COMMENT '资质证书（逗号分隔 URL）',
    service_area    VARCHAR(200) DEFAULT NULL COMMENT '服务区域',
    audit_status    VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    audit_remark    VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    rating_avg      DECIMAL(2, 1) NOT NULL DEFAULT 5.0 COMMENT '平均评分',
    rating_count    INT          NOT NULL DEFAULT 0 COMMENT '评价数',
    order_count     INT          NOT NULL DEFAULT 0 COMMENT '完成订单数',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_provider_user (user_id),
    KEY idx_audit_status (audit_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='服务人员资料表';

CREATE TABLE IF NOT EXISTS venue (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    provider_id   BIGINT        NOT NULL COMMENT '所属服务人员',
    name          VARCHAR(100)  NOT NULL COMMENT '场所名称',
    city          VARCHAR(50)   NOT NULL DEFAULT '' COMMENT '城市',
    address       VARCHAR(255)  NOT NULL COMMENT '详细地址',
    description   VARCHAR(1000) DEFAULT NULL COMMENT '介绍',
    images        VARCHAR(1000) DEFAULT NULL COMMENT '图片，逗号分隔',
    facilities    VARCHAR(500)  DEFAULT NULL COMMENT '设施，逗号分隔',
    capacity      INT           NOT NULL DEFAULT 5 COMMENT '可寄养宠物数',
    status        VARCHAR(20)   NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/CLOSED',
    deleted       TINYINT       NOT NULL DEFAULT 0,
    create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_provider (provider_id),
    KEY idx_city_status (city, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='寄养场所表';

CREATE TABLE IF NOT EXISTS service_item (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    provider_id      BIGINT        NOT NULL COMMENT '所属服务人员',
    venue_id         BIGINT        DEFAULT NULL COMMENT '寄养场所，上门服务可为空',
    type             VARCHAR(30)   NOT NULL COMMENT 'BOARDING/HOME_FEEDING/DOG_WALK',
    name             VARCHAR(100)  NOT NULL COMMENT '服务名称',
    description      VARCHAR(1000) DEFAULT NULL COMMENT '服务说明',
    price            DECIMAL(10, 2) NOT NULL COMMENT '单价',
    unit             VARCHAR(20)   NOT NULL DEFAULT 'DAY' COMMENT 'DAY/次',
    duration_minutes INT           NOT NULL DEFAULT 60 COMMENT '单次时长（分钟）',
    max_pets         INT           NOT NULL DEFAULT 1 COMMENT '同一订单最多宠物数',
    images           VARCHAR(1000) DEFAULT NULL COMMENT '图片，逗号分隔',
    status           VARCHAR(20)   NOT NULL DEFAULT 'ON' COMMENT 'ON/OFF',
    deleted          TINYINT       NOT NULL DEFAULT 0,
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_provider (provider_id),
    KEY idx_venue (venue_id),
    KEY idx_type_status (type, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='服务项目表';

CREATE TABLE IF NOT EXISTS pet (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    owner_id    BIGINT       NOT NULL COMMENT '主人ID',
    name        VARCHAR(50)  NOT NULL COMMENT '宠物名',
    species     VARCHAR(20)  NOT NULL COMMENT 'DOG/CAT/OTHER',
    breed       VARCHAR(50)  DEFAULT NULL COMMENT '品种',
    gender      VARCHAR(10)  NOT NULL DEFAULT 'UNKNOWN' COMMENT 'MALE/FEMALE/UNKNOWN',
    birthday    DATE         DEFAULT NULL COMMENT '生日',
    weight      DECIMAL(5, 2) DEFAULT NULL COMMENT '体重 kg',
    sterilized  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否绝育',
    vaccine_info VARCHAR(255) DEFAULT NULL COMMENT '疫苗信息',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像',
    remark      VARCHAR(500) DEFAULT NULL COMMENT '备注/习性',
    deleted     TINYINT      NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_owner (owner_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='宠物档案表';

CREATE TABLE IF NOT EXISTS booking (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    order_no        VARCHAR(32)   NOT NULL COMMENT '订单号',
    owner_id        BIGINT        NOT NULL COMMENT '宠物主人',
    provider_id     BIGINT        NOT NULL COMMENT '服务人员',
    venue_id        BIGINT        DEFAULT NULL COMMENT '寄养场所',
    service_item_id BIGINT        NOT NULL COMMENT '服务项目',
    pet_id          BIGINT        NOT NULL COMMENT '宠物',
    service_type    VARCHAR(30)   NOT NULL COMMENT '服务类型快照',
    service_name    VARCHAR(100)  NOT NULL COMMENT '服务名称快照',
    start_date      DATE          NOT NULL COMMENT '服务开始日期',
    end_date        DATE          DEFAULT NULL COMMENT '服务结束日期',
    days            INT           NOT NULL DEFAULT 1 COMMENT '天数',
    visits_per_day  INT           NOT NULL DEFAULT 1 COMMENT '每日上门次数',
    time_slot       VARCHAR(50)   DEFAULT NULL COMMENT '时间段，如 09:00-11:00',
    unit_price      DECIMAL(10, 2) NOT NULL COMMENT '单价快照',
    base_amount     DECIMAL(10, 2) NOT NULL COMMENT '基础金额',
    service_fee     DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '平台服务费',
    total_amount    DECIMAL(10, 2) NOT NULL COMMENT '应付总额',
    status          VARCHAR(24)   NOT NULL COMMENT '订单状态',
    remark          VARCHAR(500)  DEFAULT NULL COMMENT '备注',
    pay_channel     VARCHAR(20)   DEFAULT NULL COMMENT 'WECHAT/ALIPAY/MOCK',
    paid_time       DATETIME      DEFAULT NULL,
    accept_time     DATETIME      DEFAULT NULL COMMENT '接单时间',
    checkin_time    DATETIME      DEFAULT NULL COMMENT '签到时间',
    complete_time   DATETIME      DEFAULT NULL COMMENT '服务人员完成时间',
    confirm_time    DATETIME      DEFAULT NULL COMMENT '主人确认时间',
    cancel_time     DATETIME      DEFAULT NULL,
    cancel_reason   VARCHAR(255)  DEFAULT NULL,
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_owner (owner_id),
    KEY idx_provider (provider_id),
    KEY idx_status (status),
    KEY idx_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='预约订单表';

CREATE TABLE IF NOT EXISTS feeding_record (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    booking_id   BIGINT        NOT NULL COMMENT '订单ID',
    provider_id  BIGINT        NOT NULL COMMENT '服务人员',
    record_time  DATETIME      NOT NULL COMMENT '记录时间',
    content      VARCHAR(500)  NOT NULL COMMENT '喂养内容',
    food_amount  VARCHAR(50)   DEFAULT NULL COMMENT '喂食量',
    water        VARCHAR(50)   DEFAULT NULL COMMENT '饮水情况',
    pet_status   VARCHAR(255)  DEFAULT NULL COMMENT '宠物状态',
    weight       DECIMAL(5, 2) DEFAULT NULL COMMENT '体重 kg',
    photos       VARCHAR(1000) DEFAULT NULL COMMENT '照片，逗号分隔',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_booking (booking_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='喂养记录表';

CREATE TABLE IF NOT EXISTS review (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    booking_id  BIGINT       NOT NULL COMMENT '订单ID',
    owner_id    BIGINT       NOT NULL,
    provider_id BIGINT       NOT NULL,
    rating      TINYINT      NOT NULL COMMENT '1-5 星',
    content     VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
    images      VARCHAR(1000) DEFAULT NULL COMMENT '图片，逗号分隔',
    reply       VARCHAR(500) DEFAULT NULL COMMENT '服务人员回复',
    reply_time  DATETIME     DEFAULT NULL,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_booking (booking_id),
    KEY idx_provider (provider_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='服务评价表';

CREATE TABLE IF NOT EXISTS payment_record (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    pay_no      VARCHAR(32)   NOT NULL COMMENT '支付流水号',
    booking_id  BIGINT        NOT NULL,
    user_id     BIGINT        NOT NULL,
    channel     VARCHAR(20)   NOT NULL COMMENT 'WECHAT/ALIPAY/MOCK',
    amount      DECIMAL(10, 2) NOT NULL,
    status      VARCHAR(20)   NOT NULL COMMENT 'SUCCESS/REFUNDED',
    trade_no    VARCHAR(64)   DEFAULT NULL COMMENT '第三方交易号（模拟）',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    refund_time DATETIME      DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_no (pay_no),
    KEY idx_booking (booking_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='支付流水表';
