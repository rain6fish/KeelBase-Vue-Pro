package cn.iocoder.yudao.module.mobile.service.org;

import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgSearchRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgTreeRespVO;

/**
 * Read-only corporate directory: the department tree and a person search. Both delegate to the host's system
 * services and trim or mask fields for the phone; no business rule is copied here.
 * 只读通讯录：部门树与人员搜索。两者都委托宿主的系统服务，并为手机端裁剪或掩码字段；本模块不复制业务规则。
 */
public interface MobileOrgService {

    MobileOrgTreeRespVO getDeptTree();

    MobileOrgSearchRespVO searchUsers(String keyword, Integer pageNo, Integer pageSize);

}
