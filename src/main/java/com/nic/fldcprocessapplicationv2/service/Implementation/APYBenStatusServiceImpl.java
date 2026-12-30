package com.nic.fldcprocessapplicationv2.service.Implementation;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.nic.fldcprocessapplicationv2.repository.APYBenStatus;
import com.nic.fldcprocessapplicationv2.service.APYBenStatusService;

@Service
public class APYBenStatusServiceImpl implements APYBenStatusService {

    private final APYBenStatus apyBenStatusRepository;

    public APYBenStatusServiceImpl(APYBenStatus apyBenStatusRepository) {
        this.apyBenStatusRepository = apyBenStatusRepository;
    }

    @Override
    public boolean existsByDistrict(String family_id, Integer lgd_district_code) {
        return apyBenStatusRepository.existsByDistrict(family_id, lgd_district_code);
    }

    @Override
    public List<String> getAllMembersListByFamilyID(String family_id, Integer lgd_district_code) {
        return apyBenStatusRepository.getMembersByFamilyId(family_id, lgd_district_code);
    }

    @Override
    public List<String> getAllAnnapurnaListByFamilyID(String family_id, Integer lgd_district_code) {
        return apyBenStatusRepository.getAnnapurnaByFamilyId(family_id, lgd_district_code);
    }

    @Override
    public List<Map<String, Object>> getMemberStatusBySearchType(String search_type, String search_value,
            Integer lgd_district_code) {
        return apyBenStatusRepository.getMemberStatusBySearchType(search_type, search_value, lgd_district_code);
    }

}
