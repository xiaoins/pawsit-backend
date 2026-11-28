package com.pawsit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pawsit.common.BusinessException;
import com.pawsit.common.PageResult;
import com.pawsit.common.UserContext;
import com.pawsit.dto.pet.PetQuery;
import com.pawsit.dto.pet.PetRequest;
import com.pawsit.entity.Pet;
import com.pawsit.mapper.PetMapper;
import com.pawsit.service.PetService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class PetServiceImpl implements PetService {

    private final PetMapper petMapper;

    @Override
    public PageResult<Pet> page(PetQuery query) {
        LambdaQueryWrapper<Pet> wrapper = new LambdaQueryWrapper<Pet>()
                .eq(Pet::getOwnerId, UserContext.userId())
                .orderByDesc(Pet::getId);
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Pet::getName, keyword).or().like(Pet::getBreed, keyword));
        }
        Page<Pet> page = petMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(page);
    }

    @Override
    public Pet detail(Long id) {
        return requireOwned(id);
    }

    @Override
    public Pet create(PetRequest request) {
        Pet pet = new Pet();
        BeanUtils.copyProperties(request, pet);
        pet.setOwnerId(UserContext.userId());
        if (pet.getGender() == null) {
            pet.setGender("UNKNOWN");
        }
        if (pet.getSterilized() == null) {
            pet.setSterilized(0);
        }
        petMapper.insert(pet);
        return pet;
    }

    @Override
    public Pet update(Long id, PetRequest request) {
        Pet pet = requireOwned(id);
        BeanUtils.copyProperties(request, pet);
        pet.setId(id);
        petMapper.updateById(pet);
        return petMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        requireOwned(id);
        petMapper.deleteById(id);
    }

    private Pet requireOwned(Long id) {
        Pet pet = petMapper.selectById(id);
        if (pet == null) {
            throw new BusinessException(404, "宠物不存在");
        }
        if (!pet.getOwnerId().equals(UserContext.userId())) {
            throw new BusinessException(403, "无权操作该宠物");
        }
        return pet;
    }
}
