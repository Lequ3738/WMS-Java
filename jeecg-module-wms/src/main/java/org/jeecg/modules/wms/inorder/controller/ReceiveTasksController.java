package org.jeecg.modules.wms.inorder.controller;

import java.util.List;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.wmstask.entity.WmsTasks;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

/**
 * @Description: 收货任务
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Tag(name = "任务表")
@RestController
@RequestMapping("/inorder/receiveTasks")
@Slf4j
public class ReceiveTasksController {
    @Autowired
    private IWmsTasksService wmsTasksService;
    @Autowired
    private IWmsTasksRecordsService wmsTasksRecordsService;
    @Autowired
    private WmsStockInOrdersMapper wmsStockInOrdersMapper;

    /**
     * 待收货任务查询
     */
    @Operation(summary = "待收货任务查询")
    @GetMapping(value = "/list")
    public Result<IPage<WmsTasks>> queryPageList(WmsTasks wmsTasks,
                                                 @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                 @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                 HttpServletRequest req) {
        QueryWrapper<WmsTasks> queryWrapper = QueryGenerator.initQueryWrapper(wmsTasks, req.getParameterMap());
        queryWrapper.eq("task_type", WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode());
        applyOrderNumberFilter(queryWrapper, req.getParameter("stockInOrderNumber"));
        Page<WmsTasks> page = new Page<WmsTasks>(pageNo, pageSize);
        IPage<WmsTasks> pageList = wmsTasksService.page(page, queryWrapper);
        wmsTasksService.fillDisplayInfo(pageList.getRecords());
        return Result.OK(pageList);
    }

    /**
     * 收货记录查询
     */
    @Operation(summary = "收货记录查询")
    @GetMapping(value = "/records")
    public Result<IPage<WmsTasksRecords>> records(WmsTasksRecords wmsTasksRecords,
                                                  @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                                  @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                                  HttpServletRequest req) {
        QueryWrapper<WmsTasksRecords> queryWrapper = QueryGenerator.initQueryWrapper(wmsTasksRecords, req.getParameterMap());
        queryWrapper.eq("task_type", WarehouseDictEnum.TASK_TYPE_RECEIVING.getCode());
        applyRecordOrderNumberFilter(queryWrapper, req.getParameter("stockInOrderNumber"));
        Page<WmsTasksRecords> page = new Page<WmsTasksRecords>(pageNo, pageSize);
        IPage<WmsTasksRecords> pageList = wmsTasksRecordsService.page(page, queryWrapper);
        wmsTasksRecordsService.fillDisplayInfo(pageList.getRecords());
        return Result.OK(pageList);
    }

    /**
     * 创建收货任务
     */
    @AutoLog(value = "创建收货任务")
    @Operation(summary = "创建收货任务")
    @RequiresPermissions("inorder:receive_task:add")
    @PostMapping(value = "/add")
    public Result<String> add(@RequestParam(name = "orderIds") String orderIds,
                              @RequestParam(name = "operator") String operator) {
        if (StringUtils.isEmpty(orderIds) || StringUtils.isEmpty(operator)) {
            return Result.error("请选择入库单及执行人！");
        }
        String[] ids = orderIds.split(",");
        for (String orderId : ids) {
            if (StringUtils.isNotEmpty(orderId)) {
                wmsTasksService.createReceiveTask(orderId.trim(), operator);
            }
        }
        return Result.OK("创建成功！");
    }

    /**
     * 收货
     */
    @AutoLog(value = "收货")
    @Operation(summary = "收货")
    @RequiresPermissions("inorder:receive_task:addRecords")
    @PostMapping(value = "/addRecords")
    public Result<String> addRecords(@RequestBody WmsTasksRecords wmsTasksRecords) {
        wmsTasksService.receiveGoods(wmsTasksRecords);
        return Result.OK("添加成功！");
    }

    /**
     * 任务表-通过id查询
     */
    @Operation(summary = "任务表-通过id查询")
    @GetMapping(value = "/queryById")
    public Result<WmsTasks> queryById(@RequestParam(name = "id", required = true) String id) {
        WmsTasks wmsTasks = wmsTasksService.getById(id);
        if (wmsTasks == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(wmsTasks);
    }

    /**
     * 按入库单号过滤任务
     */
    private void applyOrderNumberFilter(QueryWrapper<WmsTasks> queryWrapper, String orderNumber) {
        if (StringUtils.isEmpty(orderNumber)) {
            return;
        }
        List<String> orderIds = wmsStockInOrdersMapper.selectList(new LambdaQueryWrapper<WmsStockInOrders>()
                        .like(WmsStockInOrders::getOrderNumber, orderNumber))
                .stream().map(WmsStockInOrders::getId).collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            queryWrapper.eq("stock_in_order_id", "__none__");
        } else {
            queryWrapper.in("stock_in_order_id", orderIds);
        }
    }

    /**
     * 按入库单号过滤收货记录
     */
    private void applyRecordOrderNumberFilter(QueryWrapper<WmsTasksRecords> queryWrapper, String orderNumber) {
        if (StringUtils.isEmpty(orderNumber)) {
            return;
        }
        List<String> orderIds = wmsStockInOrdersMapper.selectList(new LambdaQueryWrapper<WmsStockInOrders>()
                        .like(WmsStockInOrders::getOrderNumber, orderNumber))
                .stream().map(WmsStockInOrders::getId).collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            queryWrapper.eq("stock_in_order_id", "__none__");
        } else {
            queryWrapper.in("stock_in_order_id", orderIds);
        }
    }
}
