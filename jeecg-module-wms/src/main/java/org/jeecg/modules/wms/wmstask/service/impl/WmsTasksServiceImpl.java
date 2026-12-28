package org.jeecg.modules.wms.wmstask.service.impl;

import java.util.Date;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksMapper;
import org.jeecg.modules.wms.wmstask.mapper.WmsTasksRecordsMapper;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Service
public class WmsTasksServiceImpl extends ServiceImpl<WmsTasksMapper, WmsTasks> implements IWmsTasksService {
    @Autowired
    private WmsTasksMapper wmsTasksMapper;
    @Autowired
    private WmsTasksRecordsMapper wmsTasksRecordsMapper;
    @Autowired
    private WmsStockInOrdersMapper wmsStockInOrdersMapper;
    @Autowired
    private WmsStockInOrderItemsMapper wmsStockInOrderItemsMapper;
    @Autowired
    private RedisUtil redisUtil;

    /**
     * 根据入库单创建收货任务：每个入库单明细生成一条收货任务，入库单及明细状态更新为收货中
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createReceiveTask(String orderId, String operator) {
        WmsStockInOrders order = wmsStockInOrdersMapper.selectById(orderId);
        if (order == null) {
            throw new JeecgBootException("入库单不存在");
        }
        if (!WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(order.getStatus())) {
            throw new JeecgBootException("只能审核通过的入库单方可创建收货！");
        }
        List<WmsStockInOrderItems> items = wmsStockInOrderItemsMapper.selectByMainId(orderId);
        if (items == null || items.isEmpty()) {
            throw new JeecgBootException("入库单明细不能为空");
        }
        for (WmsStockInOrderItems item : items) {
            WmsTasks task = new WmsTasks();
            task.setTaskNumber(generateTaskCode());
            task.setTaskType(WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode());
            task.setTaskStatus(WarehouseDictEnum.TASK_STATUS_CREATED.getCode());
            task.setProductId(item.getProductId());
            task.setQuantity(item.getExpectedQuantity());
            task.setCompletedQuantity(0);
            task.setOperator(operator);
            task.setStockInOrderId(orderId);
            task.setStockInOrderItemId(item.getId());
            task.setTargetWarehouseId(order.getWarehouseId());
            if (!this.save(task)) {
                throw new JeecgBootException("创建收货任务失败！");
            }
        }
        // 入库单状态：审核通过 -> 收货中
        WmsStockInOrders updateOrder = new WmsStockInOrders();
        updateOrder.setId(orderId);
        updateOrder.setStatus(WarehouseDictEnum.INBOUND_RECEIVING.getCode());
        wmsStockInOrdersMapper.updateById(updateOrder);
        // 入库单明细状态：收货中
        LambdaUpdateWrapper<WmsStockInOrderItems> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(WmsStockInOrderItems::getOrderId, orderId)
                .set(WmsStockInOrderItems::getStatus, WarehouseDictEnum.INBOUND_DETAIL_RECEIVING.getCode());
        wmsStockInOrderItemsMapper.update(null, updateWrapper);
    }

    /**
     * 收货：写入收货记录，更新任务完成数量/状态、入库明细收货数量/不良品数量/状态、入库单收货总量/状态，
     * 良品生成上架任务（来源储位为本次收货储位）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receiveGoods(WmsTasksRecords record) {
        String taskId = StringUtils.isNotEmpty(record.getTaskId()) ? record.getTaskId() : record.getId();
        if (StringUtils.isEmpty(taskId)) {
            throw new JeecgBootException("收货任务参数错误");
        }
        WmsTasks task = wmsTasksMapper.selectById(taskId);
        if (task == null) {
            throw new JeecgBootException("收货任务不存在");
        }
        if (!WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode().equals(task.getTaskType())) {
            throw new JeecgBootException("该任务不是收货任务");
        }
        if (WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode().equals(task.getTaskStatus())
                || WarehouseDictEnum.TASK_STATUS_CANCELED.getCode().equals(task.getTaskStatus())) {
            throw new JeecgBootException("收货完成、作废的任务不允许收货");
        }
        Integer execQuantity = record.getExecQuantity();
        if (execQuantity == null || execQuantity <= 0) {
            throw new JeecgBootException("请输入正确的收货数量");
        }
        int completed = nvl(task.getCompletedQuantity());
        int quantity = nvl(task.getQuantity());
        if (completed + execQuantity > quantity) {
            throw new JeecgBootException("收货数量不能超过待收货数量");
        }
        Date now = new Date();
        // 1. 写收货记录
        record.setId(null);
        record.setTaskId(task.getId());
        record.setTaskNumber(task.getTaskNumber());
        record.setTaskType(task.getTaskType());
        record.setProductId(task.getProductId());
        record.setStockInOrderId(task.getStockInOrderId());
        record.setStockInOrderItemId(task.getStockInOrderItemId());
        record.setTargetWarehouseId(task.getTargetWarehouseId());
        record.setOperator(StringUtils.isNotEmpty(record.getOperator()) ? record.getOperator() : task.getOperator());
        record.setOperationTime(record.getOperationTime() != null ? record.getOperationTime() : now);
        wmsTasksRecordsMapper.insert(record);

        // 2. 更新收货任务
        task.setCompletedQuantity(completed + execQuantity);
        task.setOperationTime(now);
        if (completed + execQuantity >= quantity) {
            task.setTaskStatus(WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode());
            task.setCompletedAt(now);
        } else {
            task.setTaskStatus(WarehouseDictEnum.TASK_STATUS_EXECUTING.getCode());
        }
        wmsTasksMapper.updateById(task);

        // 3. 更新入库单明细
        boolean isDefective = WarehouseDictEnum.INVENTORY_ATTRIBUTE_DEFECTIVE.getCode().equals(record.getInventoryAttribute());
        WmsStockInOrderItems item = StringUtils.isNotEmpty(task.getStockInOrderItemId())
                ? wmsStockInOrderItemsMapper.selectById(task.getStockInOrderItemId()) : null;
        if (item != null) {
            int received = nvl(item.getReceivedQuantity()) + execQuantity;
            item.setReceivedQuantity(received);
            if (isDefective) {
                item.setDefectiveQuantity(nvl(item.getDefectiveQuantity()) + execQuantity);
            }
            if (received >= nvl(item.getExpectedQuantity())) {
                item.setStatus(WarehouseDictEnum.INBOUND_DETAIL_RECEIVED.getCode());
            } else {
                item.setStatus(WarehouseDictEnum.INBOUND_DETAIL_RECEIVING.getCode());
            }
            wmsStockInOrderItemsMapper.updateById(item);
        }

        // 4. 良品生成上架任务
        int goodQuantity = isDefective ? 0 : execQuantity;
        if (goodQuantity > 0) {
            WmsTasks putawayTask = new WmsTasks();
            putawayTask.setTaskNumber(generateTaskCode());
            putawayTask.setTaskType(WarehouseDictEnum.TASK_TYPE_PUTAWAY.getCode());
            putawayTask.setTaskStatus(WarehouseDictEnum.TASK_STATUS_CREATED.getCode());
            putawayTask.setProductId(task.getProductId());
            putawayTask.setQuantity(goodQuantity);
            putawayTask.setCompletedQuantity(0);
            putawayTask.setSourceLocationCode(record.getTargetLocationCode());
            putawayTask.setBatchNumber(record.getBatchNumber());
            putawayTask.setExpiryDate(record.getExpiryDate());
            putawayTask.setOperator(task.getOperator());
            putawayTask.setStockInOrderId(task.getStockInOrderId());
            putawayTask.setStockInOrderItemId(task.getStockInOrderItemId());
            putawayTask.setTargetWarehouseId(task.getTargetWarehouseId());
            wmsTasksMapper.insert(putawayTask);
        }

        // 5. 刷新入库单收货总量及状态
        refreshOrderReceiveInfo(task.getStockInOrderId());
    }

    /**
     * 上架：写入上架记录，更新任务、入库明细上架数量/状态、入库单已上架总量/状态
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void putawayGoods(WmsTasksRecords record) {
        // 上架弹窗提交的数据中 id 是任务id
        String taskId = StringUtils.isNotEmpty(record.getTaskId()) ? record.getTaskId() : record.getId();
        if (StringUtils.isEmpty(taskId)) {
            throw new JeecgBootException("上架任务参数错误");
        }
        WmsTasks task = wmsTasksMapper.selectById(taskId);
        if (task == null) {
            throw new JeecgBootException("上架任务不存在");
        }
        if (!WarehouseDictEnum.TASK_TYPE_PUTAWAY.getCode().equals(task.getTaskType())) {
            throw new JeecgBootException("该任务不是上架任务");
        }
        if (WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode().equals(task.getTaskStatus())
                || WarehouseDictEnum.TASK_STATUS_CANCELED.getCode().equals(task.getTaskStatus())) {
            throw new JeecgBootException("上架完成、作废的任务不允许上架");
        }
        if (StringUtils.isEmpty(record.getTargetLocationCode())) {
            throw new JeecgBootException("请选择目的储位");
        }
        Integer execQuantity = record.getExecQuantity();
        if (execQuantity == null || execQuantity <= 0) {
            throw new JeecgBootException("请输入正确的上架数量");
        }
        int completed = nvl(task.getCompletedQuantity());
        int quantity = nvl(task.getQuantity());
        if (completed + execQuantity > quantity) {
            throw new JeecgBootException("上架数量不能超过待上架数量");
        }
        Date now = new Date();
        // 1. 写上架记录
        record.setId(null);
        record.setTaskId(task.getId());
        record.setTaskNumber(task.getTaskNumber());
        record.setTaskType(task.getTaskType());
        record.setProductId(task.getProductId());
        record.setSourceLocationCode(task.getSourceLocationCode());
        record.setSourceContainerCode(task.getSourceContainerCode());
        record.setStockInOrderId(task.getStockInOrderId());
        record.setStockInOrderItemId(task.getStockInOrderItemId());
        record.setTargetWarehouseId(task.getTargetWarehouseId());
        record.setBatchNumber(StringUtils.isNotEmpty(task.getBatchNumber()) ? task.getBatchNumber() : record.getBatchNumber());
        record.setExpiryDate(task.getExpiryDate() != null ? task.getExpiryDate() : record.getExpiryDate());
        record.setOperator(StringUtils.isNotEmpty(record.getOperator()) ? record.getOperator() : task.getOperator());
        record.setOperationTime(record.getOperationTime() != null ? record.getOperationTime() : now);
        wmsTasksRecordsMapper.insert(record);

        // 2. 更新上架任务
        task.setCompletedQuantity(completed + execQuantity);
        task.setTargetLocationCode(record.getTargetLocationCode());
        task.setTargetContainerCode(record.getTargetContainerCode());
        task.setOperationTime(now);
        if (completed + execQuantity >= quantity) {
            task.setTaskStatus(WarehouseDictEnum.TASK_STATUS_COMPLETED.getCode());
            task.setCompletedAt(now);
        } else {
            task.setTaskStatus(WarehouseDictEnum.TASK_STATUS_EXECUTING.getCode());
        }
        wmsTasksMapper.updateById(task);

        // 3. 更新入库单明细
        WmsStockInOrderItems item = StringUtils.isNotEmpty(task.getStockInOrderItemId())
                ? wmsStockInOrderItemsMapper.selectById(task.getStockInOrderItemId()) : null;
        if (item != null) {
            int shelved = nvl(item.getShelvedQuantity()) + execQuantity;
            item.setShelvedQuantity(shelved);
            int goodReceived = Math.max(0, nvl(item.getReceivedQuantity()) - nvl(item.getDefectiveQuantity()));
            if (goodReceived > 0 && shelved >= goodReceived) {
                item.setStatus(WarehouseDictEnum.INBOUND_DETAIL_PUTAWAYED.getCode());
            }
            wmsStockInOrderItemsMapper.updateById(item);
        }

        // 4. 刷新入库单已上架总量及状态
        refreshOrderPutawayInfo(task.getStockInOrderId());
    }

    /**
     * 刷新入库单收货总量、不良品总量及状态
     */
    private void refreshOrderReceiveInfo(String orderId) {
        if (StringUtils.isEmpty(orderId)) {
            return;
        }
        WmsStockInOrders order = wmsStockInOrdersMapper.selectById(orderId);
        if (order == null) {
            return;
        }
        List<WmsStockInOrderItems> items = wmsStockInOrderItemsMapper.selectByMainId(orderId);
        int totalReceived = 0;
        int totalDefective = 0;
        int totalShelved = 0;
        boolean allReceived = !items.isEmpty();
        for (WmsStockInOrderItems it : items) {
            totalReceived += nvl(it.getReceivedQuantity());
            totalDefective += nvl(it.getDefectiveQuantity());
            totalShelved += nvl(it.getShelvedQuantity());
            if (nvl(it.getReceivedQuantity()) < nvl(it.getExpectedQuantity())) {
                allReceived = false;
            }
        }
        order.setTotalReceivedQuantity(totalReceived);
        order.setTotalDefectiveQuantity(totalDefective);
        order.setTotalShelvedQuantity(totalShelved);
        if (allReceived) {
            order.setStatus(WarehouseDictEnum.INBOUND_PUTAWAYING.getCode());
        } else {
            order.setStatus(WarehouseDictEnum.INBOUND_RECEIVING.getCode());
        }
        wmsStockInOrdersMapper.updateById(order);
    }

    /**
     * 刷新入库单已上架总量及状态
     */
    private void refreshOrderPutawayInfo(String orderId) {
        if (StringUtils.isEmpty(orderId)) {
            return;
        }
        WmsStockInOrders order = wmsStockInOrdersMapper.selectById(orderId);
        if (order == null) {
            return;
        }
        List<WmsStockInOrderItems> items = wmsStockInOrderItemsMapper.selectByMainId(orderId);
        int totalReceived = 0;
        int totalDefective = 0;
        int totalShelved = 0;
        boolean allReceived = !items.isEmpty();
        boolean allPutawayed = !items.isEmpty();
        for (WmsStockInOrderItems it : items) {
            totalReceived += nvl(it.getReceivedQuantity());
            totalDefective += nvl(it.getDefectiveQuantity());
            totalShelved += nvl(it.getShelvedQuantity());
            int expected = nvl(it.getExpectedQuantity());
            int received = nvl(it.getReceivedQuantity());
            int goodReceived = Math.max(0, received - nvl(it.getDefectiveQuantity()));
            int shelved = nvl(it.getShelvedQuantity());
            if (received < expected) {
                allReceived = false;
            }
            if (expected > 0 && received < expected) {
                allPutawayed = false;
            }
            if (goodReceived > 0 && shelved < goodReceived) {
                allPutawayed = false;
            }
        }
        order.setTotalReceivedQuantity(totalReceived);
        order.setTotalDefectiveQuantity(totalDefective);
        order.setTotalShelvedQuantity(totalShelved);
        if (allPutawayed) {
            order.setStatus(WarehouseDictEnum.INBOUND_PUTAWAYED.getCode());
        } else {
            order.setStatus(WarehouseDictEnum.INBOUND_PUTAWAYING.getCode());
        }
        wmsStockInOrdersMapper.updateById(order);
    }

    /**
     * 补充任务列表展示信息：商品名称、仓库名称、货主、入库单号
     */
    @Override
    public void fillDisplayInfo(List<WmsTasks> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (WmsTasks task : list) {
            if (StringUtils.isNotEmpty(task.getProductId())) {
                task.setProductName(wmsTasksMapper.selectProductName(task.getProductId()));
            }
            String warehouseId = StringUtils.isNotEmpty(task.getTargetWarehouseId())
                    ? task.getTargetWarehouseId() : task.getSourceWarehouseId();
            if (StringUtils.isNotEmpty(warehouseId)) {
                task.setWarehouseId(warehouseId);
                task.setWarehouseName(wmsTasksMapper.selectWarehouseName(warehouseId));
            }
            if (StringUtils.isNotEmpty(task.getStockInOrderId())) {
                task.setStockInOrderNumber(wmsTasksMapper.selectOrderNumber(task.getStockInOrderId()));
                String ownerId = wmsTasksMapper.selectOwnerIdByOrderId(task.getStockInOrderId());
                if (StringUtils.isNotEmpty(ownerId)) {
                    task.setOwnerName(wmsTasksMapper.selectOwnerName(ownerId));
                }
            }
        }
    }

    /**
     * 生成任务号：TSK + yyyyMMdd + 5位流水
     */
    @Override
    public String generateTaskCode() {
        String date = DateUtils.now().substring(0, 10).replaceAll("-", "");
        String key = "tsk_number" + date;
        long count = 0;
        try {
            count = redisUtil.incr(key, 1);
            if (count == 1) {
                redisUtil.expire(key, 86410L);
            }
        } catch (Exception e) {
            throw new JeecgBootException("生成任务编码异常");
        }
        return "TSK" + date + String.format("%05d", count);
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
