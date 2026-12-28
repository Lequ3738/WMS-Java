package org.jeecg.modules.wms.wmstask.service;

import java.util.List;

import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
public interface IWmsTasksService extends IService<WmsTasks> {
    /**
     * 根据入库单创建收货任务
     * @param orderId 入库单id
     * @param operator 执行人
     */
    void createReceiveTask(String orderId, String operator);

    /**
     * 收货：写收货记录、更新任务/入库明细/入库单，并生成上架任务
     * @param record 收货记录
     */
    void receiveGoods(WmsTasksRecords record);

    /**
     * 上架：写上架记录、更新任务/入库明细/入库单
     * @param record 上架记录
     */
    void putawayGoods(WmsTasksRecords record);

    /**
     * 补充任务列表的展示字段
     */
    void fillDisplayInfo(List<WmsTasks> list);

    /**
     * 生成任务号：TSK + yyyyMMdd + 5位流水
     */
    String generateTaskCode();
}
