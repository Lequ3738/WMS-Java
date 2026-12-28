package org.jeecg.modules.wms.wmstask.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Mapper
public interface WmsTasksMapper extends BaseMapper<WmsTasks> {
    /**
     * 以下为任务列表补充展示信息用的关联查询
     */
    @Select("select product_name from wms_products where id = #{id}")
    String selectProductName(@Param("id") String id);

    @Select("select order_number from wms_stock_in_orders where id = #{id}")
    String selectOrderNumber(@Param("id") String id);

    @Select("select owner_id from wms_stock_in_orders where id = #{id}")
    String selectOwnerIdByOrderId(@Param("id") String id);

    @Select("select owner_name from wms_cargo_owners where id = #{id}")
    String selectOwnerName(@Param("id") String id);

    @Select("select warehouse_name from wms_warehouses where id = #{id}")
    String selectWarehouseName(@Param("id") String id);
}
