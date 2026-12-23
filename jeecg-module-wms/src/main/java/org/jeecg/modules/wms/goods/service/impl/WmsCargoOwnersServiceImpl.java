package org.jeecg.modules.wms.goods.service.impl;

import java.util.Map;

import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.mapper.WmsCargoOwnersMapper;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 货主表
 * @Author: jeecg-boot
 * @Date:   2026-12-23
 * @Version: V1.0
 */
@Service
public class WmsCargoOwnersServiceImpl 
    extends ServiceImpl<WmsCargoOwnersMapper, WmsCargoOwners>
    implements IWmsCargoOwnersService {
    
    private static final String OWNER_CODE_KEY = "WMS_CARGO_OWNERS_CODE";

    /**  */
    @Autowired 
    private RedisUtil redisUtil;

    /**
     * 新增货主。
     * @see org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService#add(org.jeecg.modules.wms.goods.entity.WmsCargoOwners)
     */
    @Override
    public void add(WmsCargoOwners owners) {
        owners.setOwnerCode(generateOwnerCode());
        save(owners);
    }

    /**
     * 生成货主编码
     * 
     * @see org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService#generateOwnerCode()
     */
    @Override
    public String generateOwnerCode() {
        try {
            // Redis 中还没有计数器时，先从数据库已有编码初始化为最大序号，避免与已有编码重复
            if (!redisUtil.hasKey(OWNER_CODE_KEY)) {
                QueryWrapper<WmsCargoOwners> queryWrapper = new QueryWrapper<>();
                queryWrapper.select("MAX(CAST(SUBSTRING(owner_code, 2) AS UNSIGNED)) AS maxCode")
                        .apply("owner_code REGEXP '^C[0-9]+$'");
                long maxCode = 0L;
                Map<String, Object> maxMap = getMap(queryWrapper);
                if (maxMap != null) {
                    for (Object value : maxMap.values()) {
                        if (value != null) {
                            maxCode = Long.parseLong(value.toString());
                            break;
                        }
                    }
                }
                redisUtil.set(OWNER_CODE_KEY, maxCode);
            }
            return String.format("C%05d", redisUtil.incr(OWNER_CODE_KEY, 1));
        } catch (Exception e) {
            throw new RuntimeException("生成货主编码失败", e);
        }
    }
}
