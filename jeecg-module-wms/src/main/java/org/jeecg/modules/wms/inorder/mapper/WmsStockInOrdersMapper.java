package org.jeecg.modules.wms.inorder.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: 入库单主表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Mapper
public interface WmsStockInOrdersMapper extends BaseMapper<WmsStockInOrders> {
}
