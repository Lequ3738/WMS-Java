package org.jeecg.modules.wms.inorder.service;

import java.util.List;

import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 入库单明细
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
public interface IWmsStockInOrderItemsService extends IService<WmsStockInOrderItems> {
    /**
     * 通过主表id查询子表数据
     * @param mainId 主表id
     * @return 子表数据
     */
    List<WmsStockInOrderItems> selectByMainId(String mainId);
}
