package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.pet.PetQuery;
import com.pawsit.dto.pet.PetRequest;
import com.pawsit.entity.Pet;

public interface PetService {

    PageResult<Pet> page(PetQuery query);

    Pet detail(Long id);

    Pet create(PetRequest request);

    Pet update(Long id, PetRequest request);

    void delete(Long id);
}
