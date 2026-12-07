package cn.iocoder.yudao.module.mobile.service.policy;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobilePolicyRespVO;
import cn.iocoder.yudao.module.mobile.util.MobileTimeUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class MobilePolicyServiceImpl implements MobilePolicyService {

    @Value("${keelbase.mobile.min-supported-version:1.0.0}")
    private String minSupportedVersion;

    @Value("${keelbase.mobile.feature.approvals:true}")
    private boolean approvalsEnabled;

    @Value("${keelbase.mobile.feature.inbox:true}")
    private boolean inboxEnabled;

    @Value("${keelbase.mobile.feature.org:false}")
    private boolean orgEnabled;

    @Value("${keelbase.mobile.feature.ai-governance:false}")
    private boolean aiGovernanceEnabled;

    @Override
    public MobilePolicyRespVO getPolicy() {
        MobilePolicyRespVO resp = new MobilePolicyRespVO();
        resp.setMinSupportedVersion(minSupportedVersion);
        Map<String, Boolean> features = new LinkedHashMap<>();
        features.put("approvals", approvalsEnabled);
        features.put("inbox", inboxEnabled);
        features.put("org", orgEnabled);
        features.put("aiGovernance", aiGovernanceEnabled);
        resp.setFeatures(features);
        resp.setServerTime(MobileTimeUtils.now());
        return resp;
    }

}
