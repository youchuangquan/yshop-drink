package co.yixiang.yshop.module.pay.dal.mysql.merchantdetails;

import co.yixiang.yshop.module.pay.dal.dataobject.merchantdetails.WeixinPresenceRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 只判断商户配置是否有内容。查询结果是 0 或 1，不把密钥列选出来。
 */
@Mapper
public interface WeixinMerchantPresenceMapper {

    @Select("select "
            + "case when appid is not null and char_length(trim(appid)) > 0 then 1 else 0 end as appPresent, "
            + "case when mch_id is not null and char_length(trim(mch_id)) > 0 then 1 else 0 end as mchPresent, "
            + "case when key_private is not null and char_length(trim(key_private)) > 0 then 1 else 0 end as keyPresent, "
            + "case when notify_url is not null and char_length(trim(notify_url)) > 0 then 1 else 0 end as notifyPresent "
            + "from merchant_details where details_id = #{detailsId} and deleted = 0 limit 1")
    WeixinPresenceRow selectPresence(@Param("detailsId") String detailsId);

    @Select("select return_url from merchant_details where details_id = #{detailsId} and deleted = 0 limit 1")
    String selectReturnUrl(@Param("detailsId") String detailsId);

}
