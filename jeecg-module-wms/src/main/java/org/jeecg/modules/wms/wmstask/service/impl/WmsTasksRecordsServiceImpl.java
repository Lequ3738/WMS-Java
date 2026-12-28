package org.jeecg.modules.wms.wmstask.service.impl;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksMapper;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksRecordsMapper;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 任务执行记录表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Service
public class WmsTasksRecordsServiceImpl extends ServiceImpl<WmsTasksRecordsMapper, WmsTasksRecords> implements IWmsTasksRecordsService {
    @Autowired
    private WmsTasksMapper wmsTasksMapper;

    @Override
    public void fillDisplayInfo(List<WmsTasksRecords> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (WmsTasksRecords record : list) {
            if (StringUtils.isNotEmpty(record.getProductId())) {
                record.setProductName(wmsTasksMapper.selectProductName(record.getProductId()));
            }
            if (StringUtils.isNotEmpty(record.getTargetWarehouseId())) {
                record.setWarehouseId(record.getTargetWarehouseId());
                record.setWarehouseName(wmsTasksMapper.selectWarehouseName(record.getTargetWarehouseId()));
            }
            if (StringUtils.isNotEmpty(record.getStockInOrderId())) {
                record.setStockInOrderNumber(wmsTasksMapper.selectOrderNumber(record.getStockInOrderId()));
                String ownerId = wmsTasksMapper.selectOwnerIdByOrderId(record.getStockInOrderId());
                if (StringUtils.isNotEmpty(ownerId)) {
                    record.setOwnerName(wmsTasksMapper.selectOwnerName(ownerId));
                }
            }
        }
    }
}
