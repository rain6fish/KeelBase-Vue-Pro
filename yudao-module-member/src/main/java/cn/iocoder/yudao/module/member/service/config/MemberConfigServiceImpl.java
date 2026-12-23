package cn.iocoder.yudao.module.member.service.config;

import cn.iocoder.yudao.framework.common.util.collection.CollectionUtils;
import cn.iocoder.yudao.module.member.controller.admin.config.vo.MemberConfigSaveReqVO;
import cn.iocoder.yudao.module.member.convert.config.MemberConfigConvert;
import cn.iocoder.yudao.module.member.dal.dataobject.config.MemberConfigDO;
import cn.iocoder.yudao.module.member.dal.mysql.config.MemberConfigMapper;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import jakarta.annotation.Resource;
import java.util.List;

import static cn.iocoder.yudao.module.member.enums.LogRecordConstants.*;

/**
 * 会员配置 Service 实现类
 *
 * @author QingX
 */
@Service
@Validated
public class MemberConfigServiceImpl implements MemberConfigService {

    @Resource
    private MemberConfigMapper memberConfigMapper;

    @Override
    @LogRecord(type = MEMBER_CONFIG_TYPE, subType = MEMBER_CONFIG_SAVE_SUB_TYPE, bizNo = "{{#config.id}}",
            success = MEMBER_CONFIG_SAVE_SUCCESS)
    public void saveConfig(MemberConfigSaveReqVO saveReqVO) {
        MemberConfigDO config = MemberConfigConvert.INSTANCE.convert(saveReqVO);
        // 存在，则进行更新
        MemberConfigDO dbConfig = getConfig();
        if (dbConfig != null) {
            config.setId(dbConfig.getId());
            memberConfigMapper.updateById(config);
        } else {
            // 不存在，则进行插入
            memberConfigMapper.insert(config);
        }
        LogRecordContext.putVariable("config", config);
    }

    @Override
    public MemberConfigDO getConfig() {
        List<MemberConfigDO> list = memberConfigMapper.selectList();
        return CollectionUtils.getFirst(list);
    }

}
