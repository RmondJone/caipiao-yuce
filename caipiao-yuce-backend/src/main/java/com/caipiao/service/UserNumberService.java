package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import com.caipiao.domain.dto.number.SaveUserNumberParamDto;
import com.caipiao.domain.dto.number.UserNumberListParamDto;
import com.caipiao.domain.dto.number.UserNumberListResponseDto;
import com.caipiao.domain.dto.number.UserNumberResponseDto;
import com.caipiao.domain.entity.UserNumber;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.mapper.UserNumberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserNumberService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserNumberMapper userNumberMapper;
    private final LotteryRuleService lotteryRuleService;

    public UserNumberResponseDto save(Long userId, SaveUserNumberParamDto param) {
        LotteryType type = LotteryType.fromCode(param.getLotteryType());
        List<Integer> front = lotteryRuleService.validateAndNormalizeFront(type, param.getFrontNumbers(), true);
        List<Integer> back = lotteryRuleService.validateAndNormalizeBack(type, param.getBackNumbers(), true);

        UserNumber entity = new UserNumber();
        entity.setUserId(userId);
        entity.setLotteryType(type.getCode());
        entity.setIssue(param.getIssue() != null && !param.getIssue().isBlank() ? param.getIssue().trim() : null);
        entity.setFrontNumbers(lotteryRuleService.toCsv(front));
        entity.setBackNumbers(lotteryRuleService.toCsv(back));
        entity.setNote(param.getNote() != null ? param.getNote().trim() : null);
        entity.setCreateTime(LocalDateTime.now());
        userNumberMapper.insert(entity);
        return toDto(entity);
    }

    public UserNumberListResponseDto list(Long userId, UserNumberListParamDto param) {
        int pageNo = param.getPage() == null ? 1 : Math.max(1, param.getPage());
        int pageSize = param.getSize() == null ? 10 : Math.max(1, Math.min(param.getSize(), 50));
        LambdaQueryWrapper<UserNumber> wrapper = new LambdaQueryWrapper<UserNumber>()
                .eq(UserNumber::getUserId, userId)
                .orderByDesc(UserNumber::getId);
        if (param.getLotteryType() != null && !param.getLotteryType().isBlank()) {
            LotteryType type = LotteryType.fromCode(param.getLotteryType());
            wrapper.eq(UserNumber::getLotteryType, type.getCode());
        }
        Page<UserNumber> mpPage = userNumberMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<UserNumberResponseDto> list = new ArrayList<>();
        for (UserNumber entity : mpPage.getRecords()) {
            list.add(toDto(entity));
        }
        return UserNumberListResponseDto.builder()
                .total(mpPage.getTotal())
                .page(mpPage.getCurrent())
                .size(mpPage.getSize())
                .pages(mpPage.getPages())
                .list(list)
                .build();
    }

    public void delete(Long userId, Long id) {
        UserNumber entity = userNumberMapper.selectById(id);
        if (entity == null || !entity.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "号码记录不存在或无权删除");
        }
        userNumberMapper.deleteById(id);
    }

    private UserNumberResponseDto toDto(UserNumber entity) {
        LotteryType type = LotteryType.fromCode(entity.getLotteryType());
        return UserNumberResponseDto.builder()
                .id(entity.getId())
                .lotteryType(entity.getLotteryType())
                .lotteryTypeName(type.getDisplayName())
                .issue(entity.getIssue())
                .frontNumbers(lotteryRuleService.fromCsv(entity.getFrontNumbers()))
                .backNumbers(lotteryRuleService.fromCsv(entity.getBackNumbers()))
                .note(entity.getNote())
                .createTime(entity.getCreateTime() != null ? entity.getCreateTime().format(DATE_TIME_FORMATTER) : null)
                .lastCheckedIssue(entity.getLastCheckedIssue())
                .won(entity.getWon() != null && entity.getWon() == 1)
                .prizeLevel(entity.getPrizeLevel())
                .winCheckedTime(entity.getWinCheckedTime() != null
                        ? entity.getWinCheckedTime().format(DATE_TIME_FORMATTER) : null)
                .build();
    }
}
