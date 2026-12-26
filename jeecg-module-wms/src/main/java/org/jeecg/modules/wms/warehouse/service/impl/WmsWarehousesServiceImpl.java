package org.jeecg.modules.wms.warehouse.service.impl;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.warehouse.entity.WmsWarehouses;
import org.jeecg.modules.wms.warehouse.mapper.WmsWarehousesMapper;
import org.jeecg.modules.wms.warehouse.service.IWmsWarehousesService;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 仓库表
 * @Author: jeecg-boot
 * @Date:   2026-12-24
 * @Version: V1.0
 */
@Service
public class WmsWarehousesServiceImpl extends ServiceImpl<WmsWarehousesMapper, WmsWarehouses> implements IWmsWarehousesService {
    @Override
    public void add(WmsWarehouses wmsWarehouses) {
        //创建 Lambda 查询条件构造器 ，用与动态拼接wms——warehouse表的查询条件
        //使用WmsWarehouses :: getWarehoueseCode 方法引用代替手写字段名
        //好处是字段改名时可以被编译器检查，避免写错warehouse_code 这类字符串
        LambdaQueryWrapper<WmsWarehouses> ne = new LambdaQueryWrapper<WmsWarehouses>()
            .eq(WmsWarehouses::getWarehouseCode,wmsWarehouses.getWarehouseCode());

        if (this.count(ne) > 0) {
            throw new RuntimeException("仓库代码已存在");
        }
        wmsWarehouses.setStatus(WarehouseDictEnum.STATUS_CREATED.getCode());
        //调用MyBatis-Puls 提供的save 方法 ，将仓库对象插入数据库
        save(wmsWarehouses);
    }

    /*
    *
    *
    * 修改仓库信息
    * 修改前同样需要校验仓库代码的唯一性，但查询时要排除当前正在编辑的这条记录
    * 否则仓库代码没有修改时，会把自己查询出来并误判为仓库代码已存在
    *
    * */
    @Override
    public void edit(WmsWarehouses wmsWarehouses) {
        LambdaQueryWrapper<WmsWarehouses> ne = new LambdaQueryWrapper<WmsWarehouses>()
            .eq(WmsWarehouses::getWarehouseCode, wmsWarehouses.getWarehouseCode())
            .ne(WmsWarehouses::getId, wmsWarehouses.getId());
        
        if (this.count(ne) > 0) {
            throw new RuntimeException("仓库代码已存在");
        }
        updateById(wmsWarehouses);
    }

    /**
     * 启用仓库
     * 已经启用状态的仓库再次启用会被拒绝，避免重复操作
     */
    @Override
    public void enable(String id) {
        WmsWarehouses wmsWarehouses = this.getById(id);
        if (wmsWarehouses == null) {
            throw new RuntimeException("仓库不存在");
        }

        // 仓库状态为“创建”或禁用时方可启用
        if (!WarehouseDictEnum.STATUS_CREATED.getCode().equals(wmsWarehouses.getStatus())
                && !WarehouseDictEnum.STATUS_INACTIVE.getCode().equals(wmsWarehouses.getStatus())) {
            throw new JeecgBootException("仓库状态为“创建”或禁用时方可启用");
        }

        wmsWarehouses.setStatus(WarehouseDictEnum.STATUS_ACTIVE.getCode());
        this.updateById(wmsWarehouses);
    }

    /**
     * 禁用仓库
     */
    @Override
    public void disable(String id) {
        WmsWarehouses wmsWarehouses = this.getById(id);
        if (wmsWarehouses == null) {
            throw new RuntimeException("仓库不存在");
        }

        if (!WarehouseDictEnum.STATUS_ACTIVE.getCode().equals(wmsWarehouses.getStatus())) {
            throw new JeecgBootException("仓库状态为“启用”时方可禁用");
        }

        wmsWarehouses.setStatus(WarehouseDictEnum.STATUS_INACTIVE.getCode());
        this.updateById(wmsWarehouses);
    }
}
