package org.jeecg.modules.wms.inorder.service;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 入库单主表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
public interface IWmsStockInOrdersService extends IService<WmsStockInOrders> {
    /**
     * 添加入库单
     */
    void add(WmsStockInOrders wmsStockInOrders);

    /**
     * 保存主表及子表
     */
    void saveMain(WmsStockInOrders wmsStockInOrders, List<WmsStockInOrderItems> wmsStockInOrderItemsList);

    /**
     * 更新主表及子表
     */
    void updateMain(WmsStockInOrders wmsStockInOrders, List<WmsStockInOrderItems> wmsStockInOrderItemsList);

    /**
     * 删除主表及子表
     */
    void delMain(String id);

    /**
     * 批量删除主表及子表
     */
    void delBatchMain(Collection<? extends Serializable> idList);
}
