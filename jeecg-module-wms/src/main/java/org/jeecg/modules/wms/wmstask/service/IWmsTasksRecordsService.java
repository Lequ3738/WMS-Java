package org.jeecg.modules.wms.wmstask.service;

import java.util.List;

import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 任务执行记录表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
public interface IWmsTasksRecordsService extends IService<WmsTasksRecords> {
    /**
     * 补充任务记录的展示字段(商品名称、仓库名称、货主、入库单号)
     */
    void fillDisplayInfo(List<WmsTasksRecords> list);
}
