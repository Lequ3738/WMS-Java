package org.jeecg.modules.wms.goods.service;

import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 货主表
 * @Author: jeecg-boot
 * @Date:   2026-12-23
 * @Version: V1.0
 */
public interface IWmsCargoOwnersService extends IService<WmsCargoOwners> {
    
    /**
     * 货主添加
     * @param owners
     */
    public void add(WmsCargoOwners owners);

    /**
     * 生成货主编码
     * @return 字符串形式的编码
     */
    public String generateOwnerCode();
}
