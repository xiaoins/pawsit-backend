package com.pawsit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
@Schema(description = "用户")
public class SysUser extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String email;

    private String phone;

    private String password;

    private String nickname;

    private String avatar;

    @Schema(description = "OWNER/PROVIDER/ADMIN")
    private String role;

    private String wxOpenid;

    private String aliOpenid;

    @Schema(description = "1启用 0禁用")
    private Integer status;
}
