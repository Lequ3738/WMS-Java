package org.jeecg.modules.wms.inorder.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: 入库单明细
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Mapper
public interface WmsStockInOrderItemsMapper extends BaseMapper<WmsStockInOrderItems> {
    /**
     * 通过主表id删除子表数据
     * @param mainId 主表id
     * @return 删除条数
     */
    boolean deleteByMainId(@Param("mainId") String mainId);

    /**
     * 通过主表id查询子表数据(关联商品名称、编码)
     * @param mainId 主表id
     * @return 子表数据
     */
    List<WmsStockInOrderItems> selectByMainId(@Param("mainId") String mainId);
}
