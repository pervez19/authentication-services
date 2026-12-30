package com.mycompany.authenticationservices.serviceImpl;


import com.mycompany.authenticationservices.dto.PagedResult;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.filter.SearchFilter;
import com.mycompany.authenticationservices.mapper.*;
import com.mycompany.authenticationservices.repository.PermissionRepository;
import com.mycompany.authenticationservices.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private static final Set<String> SORT_FIELDS = Set.of("name", "value", "createdAt", "updatedAt");

    private final PermissionRepository permissionRepository;

    @Override
    public PermissionEntity getPermissionById(String accountId, Long id) {
        return permissionRepository.findReadableById(id, accountId)
                .orElseThrow(() -> new DataNotFoundException("Permission not found for this id" + id));
    }

    @Override
    public Object findAll(String accountId, SearchFilter filter) {
        if (filter.pagedResult()) {
            return PagedResult.of(permissionRepository.search(accountId, filter.searchPattern(), filter.toPageable(SORT_FIELDS, "createdAt")),
                    PermissionMapper.entityToDto());
        }
        return ListResultBuilder.build(permissionRepository.search(accountId, filter.searchPattern(), filter.toSort(SORT_FIELDS, "createdAt")),
                PermissionMapper.entityToDto());
    }

    @Override
    public Set<PermissionEntity> getSharedPermissions() {
        return new HashSet<>(permissionRepository.findAllByAccountIdIsNull());
    }
}
