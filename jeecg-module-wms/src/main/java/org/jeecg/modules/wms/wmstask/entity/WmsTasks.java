package org.jeecg.modules.wms.wmstask.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;

import org.jeecg.common.aspect.annotation.Dict;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @Description: 任务表
 * @Author: jeecg-boot
 * @Date:   2026-12-27
 * @Version: V1.0
 */
@Data
@TableName("wms_tasks")
@Schema(description = "任务表")
public class WmsTasks implements Serializable {
    private static final long serialVersionUID = 1L;

    /**主键*/
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "主键")
    private java.lang.String id;
    /**创建人*/
    @Schema(description = "创建人")
    private java.lang.String createBy;
    /**创建日期*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建日期")
    private java.util.Date createTime;
    /**更新人*/
    @Schema(description = "更新人")
    private java.lang.String updateBy;
    /**更新日期*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新日期")
    private java.util.Date updateTime;
    /**所属部门*/
    @Schema(description = "所属部门")
    private java.lang.String sysOrgCode;
    /**任务号*/
    @Excel(name = "任务号", width = 15)
    @Schema(description = "任务号")
    private java.lang.String taskNumber;
    /**任务类型*/
    @Excel(name = "任务类型", width = 15, dicCode = "task_type")
    @Dict(dicCode = "task_type")
    @Schema(description = "任务类型")
    private java.lang.String taskType;
    /**任务状态*/
    @Excel(name = "任务状态", width = 15, dicCode = "task_status")
    @Dict(dicCode = "task_status")
    @Schema(description = "任务状态")
    private java.lang.String taskStatus;
    /**商品id*/
    @Schema(description = "商品id")
    private java.lang.String productId;
    /**数量*/
    @Schema(description = "数量")
    private java.lang.Integer quantity;
    /**完成数量*/
    @Schema(description = "完成数量")
    private java.lang.Integer completedQuantity;
    /**来源储位编码*/
    @Schema(description = "来源储位编码")
    private java.lang.String sourceLocationCode;
    /**目的储位编码*/
    @Schema(description = "目的储位编码")
    private java.lang.String targetLocationCode;
    /**来源容器编码*/
    @Schema(description = "来源容器编码")
    private java.lang.String sourceContainerCode;
    /**目的容器编码*/
    @Schema(description = "目的容器编码")
    private java.lang.String targetContainerCode;
    /**执行人*/
    @Schema(description = "执行人")
    private java.lang.String operator;
    /**执行时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "执行时间")
    private java.util.Date operationTime;
    /**完成时间*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "完成时间")
    private java.util.Date completedAt;
    /**入库单id*/
    @Schema(description = "入库单id")
    private java.lang.String stockInOrderId;
    /**入库明细id*/
    @Schema(description = "入库明细id")
    private java.lang.String stockInOrderItemId;
    /**波次单id*/
    @Schema(description = "波次单id")
    private java.lang.String waveOrderId;
    /**批次号*/
    @Schema(description = "批次号")
    private java.lang.String batchNumber;
    /**保质期*/
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "保质期")
    private java.util.Date expiryDate;
    /**出库单id*/
    @Schema(description = "出库单id")
    private java.lang.String outOrderId;
    /**波次拣货明细id*/
    @Schema(description = "波次拣货明细id")
    private java.lang.String waveSkuSummaryId;
    /**目的仓库*/
    @Schema(description = "目的仓库")
    private java.lang.String targetWarehouseId;
    /**来源仓库*/
    @Schema(description = "来源仓库")
    private java.lang.String sourceWarehouseId;

    /**以下为列表展示用的关联字段，不对应数据库列*/
    @TableField(exist = false)
    @Schema(description = "货主名称")
    private java.lang.String ownerName;
    @TableField(exist = false)
    @Schema(description = "商品名称")
    private java.lang.String productName;
    @TableField(exist = false)
    @Schema(description = "仓库名称")
    private java.lang.String warehouseName;
    @TableField(exist = false)
    @Schema(description = "仓库id(展示用别名)")
    private java.lang.String warehouseId;
    @TableField(exist = false)
    @Schema(description = "入库单号")
    private java.lang.String stockInOrderNumber;
}
