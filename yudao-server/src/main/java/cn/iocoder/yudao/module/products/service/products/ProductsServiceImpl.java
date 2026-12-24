package cn.iocoder.yudao.module.products.service.products;

import cn.hutool.core.collection.CollUtil;
import cn.iocoder.yudao.server.enums.LogRecordConstants;
import com.mzt.logapi.context.LogRecordContext;
import com.mzt.logapi.starter.annotation.LogRecord;
import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import cn.iocoder.yudao.module.products.controller.admin.products.vo.*;
import cn.iocoder.yudao.module.products.dal.dataobject.products.ProductsDO;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;

import cn.iocoder.yudao.module.products.dal.mysql.products.ProductsMapper;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.diffList;
import static cn.iocoder.yudao.module.products.enums.ErrorCodeConstants.*;

/**
 * 产品（生成） Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ProductsServiceImpl implements ProductsService {

    @Resource
    private ProductsMapper productsMapper;

    @Override
    @LogRecord(type = LogRecordConstants.SERVER_PRODUCTS_TYPE, subType = LogRecordConstants.SERVER_PRODUCTS_CREATE_SUB_TYPE,
            bizNo = "{{#newId}}", success = LogRecordConstants.SERVER_PRODUCTS_CREATE_SUCCESS)
    public Long createProducts(ProductsSaveReqVO createReqVO) {
        // 插入
        ProductsDO products = BeanUtils.toBean(createReqVO, ProductsDO.class);
        productsMapper.insert(products);
        LogRecordContext.putVariable("newId", products.getId());

        // 返回
        return products.getId();
    }

    @Override
    @LogRecord(type = LogRecordConstants.SERVER_PRODUCTS_TYPE, subType = LogRecordConstants.SERVER_PRODUCTS_UPDATE_SUB_TYPE,
            bizNo = "{{#updateReqVO.id}}", success = LogRecordConstants.SERVER_PRODUCTS_UPDATE_SUCCESS)
    public void updateProducts(ProductsSaveReqVO updateReqVO) {
        // 校验存在
        validateProductsExists(updateReqVO.getId());
        // 更新
        ProductsDO updateObj = BeanUtils.toBean(updateReqVO, ProductsDO.class);
        productsMapper.updateById(updateObj);
    }

    @Override
    @LogRecord(type = LogRecordConstants.SERVER_PRODUCTS_TYPE, subType = LogRecordConstants.SERVER_PRODUCTS_DELETE_SUB_TYPE,
            bizNo = "{{#id}}", success = LogRecordConstants.SERVER_PRODUCTS_DELETE_SUCCESS)
    public void deleteProducts(Long id) {
        // 校验存在
        validateProductsExists(id);
        // 删除
        productsMapper.deleteById(id);
    }

    @Override
    @LogRecord(type = LogRecordConstants.SERVER_PRODUCTS_TYPE, subType = LogRecordConstants.SERVER_PRODUCTS_DELETE_LIST_SUB_TYPE,
            bizNo = "{{#ids[0]}}", success = LogRecordConstants.SERVER_PRODUCTS_DELETE_LIST_SUCCESS)
        public void deleteProductsListByIds(List<Long> ids) {
        // 删除
        productsMapper.deleteByIds(ids);
        }


    private void validateProductsExists(Long id) {
        if (productsMapper.selectById(id) == null) {
            throw exception(PRODUCTS_NOT_EXISTS);
        }
    }

    @Override
    public ProductsDO getProducts(Long id) {
        return productsMapper.selectById(id);
    }

    @Override
    public PageResult<ProductsDO> getProductsPage(ProductsPageReqVO pageReqVO) {
        return productsMapper.selectPage(pageReqVO);
    }

}