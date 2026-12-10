package cn.iocoder.yudao.module.mobile.service.org;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgDeptVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgSearchRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgTreeRespVO;
import cn.iocoder.yudao.module.mobile.controller.admin.mobile.vo.MobileOrgUserVO;
import cn.iocoder.yudao.module.mobile.util.MobileMaskUtils;
import cn.iocoder.yudao.module.mobile.util.MobileTimeUtils;
import cn.iocoder.yudao.module.system.api.dept.DeptApi;
import cn.iocoder.yudao.module.system.api.dept.dto.DeptRespDTO;
import cn.iocoder.yudao.module.system.controller.admin.dept.vo.dept.DeptListReqVO;
import cn.iocoder.yudao.module.system.dal.dataobject.dept.DeptDO;
import cn.iocoder.yudao.module.system.dal.dataobject.user.AdminUserDO;
import cn.iocoder.yudao.module.system.service.dept.DeptService;
import cn.iocoder.yudao.module.system.service.user.AdminUserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.ORG_KEYWORD_INVALID;
import static cn.iocoder.yudao.module.mobile.enums.ErrorCodeConstants.ORG_KEYWORD_REQUIRED;

@Service
public class MobileOrgServiceImpl implements MobileOrgService {

    private static final int MAX_TREE_NODES = 5000;
    private static final int MAX_TREE_DEPTH = 64;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_PAGE_NO = 10_000;
    private static final int MAX_SEARCH_RESULTS = 500;
    private static final int MAX_KEYWORD_LENGTH = 50;

    @Resource
    private DeptService deptService;
    @Resource
    private AdminUserService adminUserService;
    @Resource
    private DeptApi deptApi;

    @Override
    public MobileOrgTreeRespVO getDeptTree() {
        DeptListReqVO reqVO = new DeptListReqVO();
        reqVO.setStatus(CommonStatusEnum.ENABLE.getStatus());
        List<DeptDO> depts = deptService.getDeptList(reqVO);
        depts.sort(Comparator
                .comparing(DeptDO::getSort, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(DeptDO::getId, Comparator.nullsLast(Long::compareTo)));

        Map<Long, DeptDO> byId = new LinkedHashMap<>();
        for (DeptDO dept : depts) {
            byId.put(dept.getId(), dept);
        }
        Map<Long, List<DeptDO>> childrenMap = new LinkedHashMap<>();
        List<DeptDO> roots = new ArrayList<>();
        for (DeptDO dept : depts) {
            Long parentId = dept.getParentId();
            if (parentId == null || Objects.equals(parentId, DeptDO.PARENT_ID_ROOT) || !byId.containsKey(parentId)) {
                roots.add(dept);
            } else {
                childrenMap.computeIfAbsent(parentId, key -> new ArrayList<>()).add(dept);
            }
        }

        NodeBudget budget = new NodeBudget(MAX_TREE_NODES);
        Set<Long> visited = new HashSet<>();
        List<MobileOrgDeptVO> list = new ArrayList<>();
        for (DeptDO root : roots) {
            if (budget.exhausted()) {
                break;
            }
            MobileOrgDeptVO node = buildDept(root, childrenMap, visited, budget, 0);
            if (node != null) {
                list.add(node);
            }
        }

        MobileOrgTreeRespVO resp = new MobileOrgTreeRespVO();
        resp.setList(list);
        resp.setTruncated(budget.truncated);
        resp.setServerTime(MobileTimeUtils.now());
        return resp;
    }

    @Override
    public MobileOrgSearchRespVO searchUsers(String keyword, Integer pageNo, Integer pageSize) {
        String trimmed = keyword == null ? null : keyword.trim();
        if (StrUtil.isEmpty(trimmed)) {
            throw exception(ORG_KEYWORD_REQUIRED);
        }
        if (trimmed.length() > MAX_KEYWORD_LENGTH) {
            throw exception(ORG_KEYWORD_INVALID);
        }
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : Math.min(pageNo, MAX_PAGE_NO);
        int safePageSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);

        List<AdminUserDO> users = adminUserService.getUserListByNickname(trimmed);
        List<AdminUserDO> enabled = new ArrayList<>();
        for (AdminUserDO user : users) {
            if (CommonStatusEnum.isEnable(user.getStatus())) {
                enabled.add(user);
            }
        }
        enabled.sort(Comparator.comparing(AdminUserDO::getId, Comparator.nullsLast(Long::compareTo)));

        boolean truncated = enabled.size() > MAX_SEARCH_RESULTS;
        int total = Math.min(enabled.size(), MAX_SEARCH_RESULTS);
        long start = (long) (safePageNo - 1) * safePageSize;
        List<AdminUserDO> page;
        if (start >= total) {
            page = List.of();
        } else {
            int from = (int) start;
            int to = (int) Math.min(start + safePageSize, total);
            page = enabled.subList(from, to);
        }

        Set<Long> deptIds = new HashSet<>();
        for (AdminUserDO user : page) {
            if (user.getDeptId() != null) {
                deptIds.add(user.getDeptId());
            }
        }
        Map<Long, DeptRespDTO> deptMap = deptApi.getDeptMap(deptIds);

        List<MobileOrgUserVO> list = new ArrayList<>(page.size());
        for (AdminUserDO user : page) {
            MobileOrgUserVO item = new MobileOrgUserVO();
            item.setUserId(Objects.toString(user.getId(), null));
            item.setNickname(user.getNickname());
            item.setAvatar(user.getAvatar());
            item.setDeptId(Objects.toString(user.getDeptId(), null));
            DeptRespDTO dept = user.getDeptId() != null ? deptMap.get(user.getDeptId()) : null;
            item.setDeptName(dept != null ? dept.getName() : null);
            item.setMobile(MobileMaskUtils.maskMobile(user.getMobile()));
            list.add(item);
        }

        MobileOrgSearchRespVO resp = new MobileOrgSearchRespVO();
        resp.setList(list);
        resp.setTotal((long) total);
        resp.setPageNo(safePageNo);
        resp.setPageSize(safePageSize);
        resp.setTruncated(truncated);
        resp.setServerTime(MobileTimeUtils.now());
        return resp;
    }

    private MobileOrgDeptVO buildDept(DeptDO dept, Map<Long, List<DeptDO>> childrenMap, Set<Long> visited,
                                      NodeBudget budget, int depth) {
        if (depth > MAX_TREE_DEPTH) {
            budget.truncated = true;
            return null;
        }
        if (!visited.add(dept.getId())) {
            budget.truncated = true;
            return null;
        }
        if (!budget.take()) {
            return null;
        }
        MobileOrgDeptVO node = new MobileOrgDeptVO();
        node.setId(Objects.toString(dept.getId(), null));
        node.setParentId(Objects.toString(dept.getParentId(), null));
        node.setName(dept.getName());
        node.setSort(dept.getSort());
        node.setLeaderUserId(Objects.toString(dept.getLeaderUserId(), null));
        List<MobileOrgDeptVO> children = new ArrayList<>();
        for (DeptDO child : childrenMap.getOrDefault(dept.getId(), List.of())) {
            if (budget.exhausted()) {
                budget.truncated = true;
                break;
            }
            MobileOrgDeptVO childNode = buildDept(child, childrenMap, visited, budget, depth + 1);
            if (childNode != null) {
                children.add(childNode);
            }
        }
        node.setChildren(children);
        return node;
    }

    private static class NodeBudget {

        private int remaining;
        private boolean truncated;

        private NodeBudget(int max) {
            this.remaining = max;
        }

        private boolean take() {
            if (remaining <= 0) {
                truncated = true;
                return false;
            }
            remaining--;
            return true;
        }

        private boolean exhausted() {
            return remaining <= 0;
        }

    }

}
