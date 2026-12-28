package org.jeecg.modules.wms.inorder.service.impl;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.jeecg.modules.wms.inorder.vo.WmsStockInOrdersPage;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 入库单主表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Service
public class WmsStockInOrdersServiceImpl extends ServiceImpl<WmsStockInOrdersMapper, WmsStockInOrders> implements IWmsStockInOrdersService {
    @Autowired
    private WmsStockInOrdersMapper wmsStockInOrdersMapper;
    @Autowired
    private WmsStockInOrderItemsMapper wmsStockInOrderItemsMapper;
    @Autowired
    private IWmsStockInOrderItemsService wmsStockInOrderItemsService;
    @Autowired
    private RedisUtil redisUtil;

    /**
     * 添加入库单
     */
    @Override
    public void add(WmsStockInOrders wmsStockInOrders) {
        //生成入库单号
        String orderNumber = generateOrderNumber();
        wmsStockInOrders.setOrderNumber(orderNumber);

        //默认状态为初始状态
        wmsStockInOrders.setStatus(WarehouseDictEnum.INBOUND_INITIAL.getCode());
        wmsStockInOrdersMapper.insert(wmsStockInOrders);
    }

    /**
     * 保存主表及子表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveMain(WmsStockInOrders wmsStockInOrders, List<WmsStockInOrderItems> wmsStockInOrderItemsList) {
        wmsStockInOrdersMapper.insert(wmsStockInOrders);
        if (wmsStockInOrderItemsList != null && wmsStockInOrderItemsList.size() > 0) {
            for (WmsStockInOrderItems entity : wmsStockInOrderItemsList) {
                entity.setOrderId(wmsStockInOrders.getId());
                entity.setStatus(WarehouseDictEnum.INBOUND_DETAIL_INITIAL.getCode());
                entity.setReceivedQuantity(0);
                entity.setShelvedQuantity(0);
                entity.setDefectiveQuantity(0);
                wmsStockInOrderItemsMapper.insert(entity);
            }
        }
    }

    /**
     * 更新主表及子表
     * 只有初始状态、审核失败状态方可修改
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMain(WmsStockInOrders wmsStockInOrders, List<WmsStockInOrderItems> wmsStockInOrderItemsList) {
        if (wmsStockInOrders == null || StringUtils.isEmpty(wmsStockInOrders.getId())) {
            throw new JeecgBootException("入库单信息不能为空");
        }
        WmsStockInOrders old = wmsStockInOrdersMapper.selectById(wmsStockInOrders.getId());
        if (old == null) {
            throw new JeecgBootException("入库单不存在");
        }
        String status = old.getStatus();
        if (!WarehouseDictEnum.INBOUND_INITIAL.getCode().equals(status)
                && !WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(status)) {
            throw new JeecgBootException("初始状态、审核失败状态方可修改");
        }
        List<WmsStockInOrderItems> items = mergeItems(wmsStockInOrderItemsList);
        // 只允许修改可编辑字段，保留单号、状态等系统字段
        old.setOrderType(wmsStockInOrders.getOrderType());
        old.setSourceNumber(wmsStockInOrders.getSourceNumber());
        old.setOwnerId(wmsStockInOrders.getOwnerId());
        old.setExpectedArrivalTime(wmsStockInOrders.getExpectedArrivalTime());
        old.setRemarks(wmsStockInOrders.getRemarks());
        old.setWarehouseId(wmsStockInOrders.getWarehouseId());
        old.setTotalExpectedQuantity(sumExpectedQuantity(items));
        wmsStockInOrdersMapper.updateById(old);

        wmsStockInOrderItemsMapper.deleteByMainId(old.getId());
        for (WmsStockInOrderItems entity : items) {
            entity.setOrderId(old.getId());
            entity.setStatus(WarehouseDictEnum.INBOUND_DETAIL_INITIAL.getCode());
            entity.setReceivedQuantity(0);
            entity.setShelvedQuantity(0);
            entity.setDefectiveQuantity(0);
        }
        boolean saved = wmsStockInOrderItemsService.saveBatch(items);
        if (!saved) {
            throw new JeecgBootException("保存失败");
        }
    }

    /**
     * 明细校验、合并：同一商品多行合并数量，过滤空行
     */
    private List<WmsStockInOrderItems> mergeItems(List<WmsStockInOrderItems> itemList) {
        if (itemList == null || itemList.isEmpty()) {
            throw new JeecgBootException("入库单明细不能为空");
        }
        Map<String, WmsStockInOrderItems> merged = new LinkedHashMap<>();
        for (WmsStockInOrderItems item : itemList) {
            if (item == null || StringUtils.isEmpty(item.getProductId())) {
                continue;
            }
            if (item.getExpectedQuantity() == null || item.getExpectedQuantity() <= 0) {
                throw new JeecgBootException("采购数量必须大于0");
            }
            WmsStockInOrderItems exist = merged.get(item.getProductId());
            if (exist == null) {
                WmsStockInOrderItems copy = new WmsStockInOrderItems();
                copy.setProductId(item.getProductId());
                copy.setProductName(item.getProductName());
                copy.setRemarks(item.getRemarks());
                copy.setExpectedQuantity(item.getExpectedQuantity());
                copy.setId(null);
                merged.put(item.getProductId(), copy);
            } else {
                exist.setExpectedQuantity(exist.getExpectedQuantity() + item.getExpectedQuantity());
            }
        }
        if (merged.isEmpty()) {
            throw new JeecgBootException("入库单明细不能为空");
        }
        return new ArrayList<>(merged.values());
    }

    private Integer sumExpectedQuantity(List<WmsStockInOrderItems> items) {
        int total = 0;
        for (WmsStockInOrderItems item : items) {
            total += item.getExpectedQuantity() == null ? 0 : item.getExpectedQuantity();
        }
        return total;
    }

    /**
     * 删除主表及子表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delMain(String id) {
        wmsStockInOrderItemsMapper.deleteByMainId(id);
        wmsStockInOrdersMapper.deleteById(id);
    }

    /**
     * 批量删除主表及子表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delBatchMain(Collection<? extends Serializable> idList) {
        for (Serializable id : idList) {
            wmsStockInOrderItemsMapper.deleteByMainId(id.toString());
            wmsStockInOrdersMapper.deleteById(id);
        }
    }

    /**
     * 生成入库单号
     */
    public String generateOrderNumber() {
        String time = DateUtils.now().substring(0, 10).replace("-", "");

        String key = "wms:asn_number" + time;

        long incr = redisUtil.incr(key, 1);

        if (incr == 1) {
            //设置过期时间，设置24小时+10秒的目的是避免并发产生的订单号重复
            redisUtil.expire(key, 24 * 60 * 60 + 10);
        }
        //将incr组成4位字符串
        String incrStr = String.format("%04d", incr);
        String orderNumber = "ASN" + time + incrStr;

        return orderNumber;
    }
}
