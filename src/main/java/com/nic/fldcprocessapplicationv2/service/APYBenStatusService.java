package com.nic.fldcprocessapplicationv2.service;

import java.util.List;
import java.util.Map;

public interface APYBenStatusService {

    public boolean existsByDistrict(String family_id, Integer lgd_district_code);

    public List<String> getAllMembersListByFamilyID(String family_id, Integer lgd_district_code);

    public List<String> getAllAnnapurnaListByFamilyID(String family_id, Integer lgd_district_code);

    public List<Map<String, Object>> getMemberStatusBySearchType(String search_type, String search_value,
            Integer lgd_district_code);
}
