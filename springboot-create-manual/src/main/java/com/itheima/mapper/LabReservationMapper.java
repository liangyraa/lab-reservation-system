package com.itheima.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.entity.LabReservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface LabReservationMapper extends BaseMapper<LabReservation> {

    @Select("<script>"
            + "SELECT "
            + "lr.*, "
            + "CASE "
            + "WHEN lr.user_type = 1 THEN s.name "
            + "WHEN lr.user_type = 2 THEN t.name "
            + "ELSE a.name END AS userName, "
            + "l.lab_name AS labName, "
            + "l.location AS labLocation, "
            + "a2.name AS approverName "
            + "FROM lab_reservation lr "
            + "LEFT JOIN student s ON lr.user_id = s.id AND lr.user_type = 1 "
            + "LEFT JOIN teacher t ON lr.user_id = t.id AND lr.user_type = 2 "
            + "LEFT JOIN admin a ON lr.user_id = a.id AND lr.user_type = 3 "
            + "LEFT JOIN lab l ON lr.lab_id = l.id "
            + "LEFT JOIN admin a2 ON lr.approver_id = a2.id "
            + "<where>"
            + "<if test='status != null and status != \"\"'>"
            + "  lr.status = #{status} "
            + "</if>"
            + "</where>"
            + "ORDER BY lr.create_time DESC"
            + "</script>")
    List<LabReservation> selectListByStatus(@Param("status") String status);

    @Select("SELECT "
            + "lr.*, "
            + "l.lab_name AS labName, "
            + "l.location AS labLocation "
            + "FROM lab_reservation lr "
            + "LEFT JOIN lab l ON lr.lab_id = l.id "
            + "WHERE lr.user_id = #{userId} "
            + "AND lr.user_type = #{userType} "
            + "ORDER BY lr.create_time DESC")
    List<LabReservation> selectByUserIdWithLabName(@Param("userId") Long userId, @Param("userType") Integer userType);
}