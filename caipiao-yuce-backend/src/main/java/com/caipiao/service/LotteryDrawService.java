package com.caipiao.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import com.caipiao.config.dynamic.DynamicConfigService;
import com.caipiao.domain.dto.lottery.LotteryDrawPageResponseDto;
import com.caipiao.domain.dto.lottery.LotteryDrawResponseDto;
import com.caipiao.domain.dto.lottery.LotterySyncResponseDto;
import com.caipiao.domain.dto.lottery.LotterySyncResultItemDto;
import com.caipiao.domain.dto.lottery.PrizeGradeDto;
import com.caipiao.domain.entity.LotteryDraw;
import com.caipiao.lottery.LotteryRuleService;
import com.caipiao.lottery.LotteryType;
import com.caipiao.mapper.LotteryDrawMapper;
import com.caipiao.mq.LotterySyncMessage;
import com.caipiao.mq.LotterySyncNotifier;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class LotteryDrawService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Map<Integer, String> SSQ_PRIZE_NAMES = Map.of(
            1, "一等奖", 2, "二等奖", 3, "三等奖", 4, "四等奖", 5, "五等奖", 6, "六等奖"
    );

    private final LotteryDrawMapper lotteryDrawMapper;
    private final LotteryRuleService lotteryRuleService;
    private final ObjectMapper objectMapper;
    private final DynamicConfigService configService;
    private final LotterySyncNotifier syncNotifier;

    @Value("${caipiao.lottery.sync.ssq-url:https://www.cwl.gov.cn/cwl_admin/front/cwlkj/search/kjxx/findDrawNotice}")
    private String ssqUrl;

    @Value("${caipiao.lottery.sync.dlt-url:https://webapi.sporttery.cn/gateway/lottery/getHistoryPageListV1.qry}")
    private String dltUrl;

    @Value("${caipiao.lottery.sync.max-pages:5}")
    private int defaultMaxPages;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    public LotterySyncResponseDto sync(String lotteryTypeCode, Integer pages) {
        List<LotteryType> targets = new ArrayList<>();
        if (lotteryTypeCode == null || lotteryTypeCode.isBlank()) {
            Collections.addAll(targets, LotteryType.values());
        } else {
            targets.add(LotteryType.fromCode(lotteryTypeCode));
        }
        int effectivePages = resolvePages(pages);
        List<LotterySyncResultItemDto> results = new ArrayList<>();
        for (LotteryType type : targets) {
            results.add(syncSingle(type, effectivePages));
        }
        return LotterySyncResponseDto.builder().results(results).build();
    }

    public LotterySyncResultItemDto syncSingle(LotteryType type, int pages) {
        int fetched = 0;
        int inserted = 0;
        int updated = 0;
        int pagesScanned = 0;
        try {
            for (int pageNo = 1; pageNo <= pages; pageNo++) {
                List<LotteryDraw> pageDraws = fetchPage(type, pageNo);
                pagesScanned++;
                if (pageDraws.isEmpty()) {
                    break;
                }
                fetched += pageDraws.size();
                for (LotteryDraw draw : pageDraws) {
                    boolean isNew = upsert(draw);
                    if (isNew) {
                        inserted++;
                    } else {
                        updated++;
                    }
                }
                // 福彩官网接口不支持分页，一次返回全量数据
                if (type == LotteryType.SSQ || pageDraws.size() < 100) {
                    break;
                }
            }
            LotterySyncResultItemDto item = LotterySyncResultItemDto.builder()
                    .lotteryType(type.getCode())
                    .success(true)
                    .fetched(fetched)
                    .inserted(inserted)
                    .updated(updated)
                    .pagesScanned(pagesScanned)
                    .message("同步完成：抓取 " + fetched + " 期，新增 " + inserted + " 期，更新 " + updated + " 期")
                    .build();
            syncNotifier.notifySynced(LotterySyncMessage.builder()
                    .lotteryType(type.getCode())
                    .fetched(fetched)
                    .inserted(inserted)
                    .updated(updated)
                    .success(true)
                    .syncedAt(LocalDateTime.now().format(DATE_TIME_FORMATTER))
                    .build());
            log.info("开奖数据同步完成: type={}, fetched={}, inserted={}, updated={}", type.getCode(), fetched, inserted, updated);
            return item;
        } catch (Exception e) {
            log.warn("开奖数据同步失败: type={}, error={}", type.getCode(), e.getMessage());
            return LotterySyncResultItemDto.builder()
                    .lotteryType(type.getCode())
                    .success(false)
                    .fetched(fetched)
                    .inserted(inserted)
                    .updated(updated)
                    .pagesScanned(pagesScanned)
                    .message("同步失败: " + e.getMessage())
                    .build();
        }
    }

    private int resolvePages(Integer pages) {
        if (pages != null && pages > 0) {
            return Math.min(pages, 30);
        }
        String configPages = configService.getConfig("LOTTERY_SYNC_MAX_PAGES", String.valueOf(defaultMaxPages));
        try {
            return Math.max(1, Math.min(Integer.parseInt(configPages.trim()), 30));
        } catch (NumberFormatException e) {
            return Math.max(1, Math.min(defaultMaxPages, 30));
        }
    }

    private List<LotteryDraw> fetchPage(LotteryType type, int pageNo) throws Exception {
        if (type == LotteryType.SSQ) {
            // 不传 issueCount，否则官网只返回最近 100 期；该接口忽略 pageNo/pageSize，一次返回全部可用历史
            String url = ssqUrl + "?name=ssq";
            String body = executeGet(url, "https://www.cwl.gov.cn/");
            return parseSsqPage(body);
        }
        String url = dltUrl + "?gameNo=85&provinceId=0&pageSize=100&isVerify=1&pageNo=" + pageNo;
        String body = executeGet(url, "https://static.sporttery.cn/");
        return parseDltPage(body);
    }

    private String executeGet(String url, String referer) throws Exception {
        Request request = new Request.Builder()
                .url(url)
                .addHeader("Referer", referer)
                .addHeader("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36")
                .addHeader("Accept", "application/json, text/plain, */*")
                .get()
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new IllegalStateException("数据源 HTTP " + response.code());
            }
            return response.body().string();
        }
    }

    private List<LotteryDraw> parseSsqPage(String body) throws Exception {
        List<LotteryDraw> draws = new ArrayList<>();
        JsonNode root = objectMapper.readTree(body);
        JsonNode result = root.path("result");
        if (!result.isArray()) {
            return draws;
        }
        for (JsonNode node : result) {
            String issue = node.path("code").asText("");
            if (issue.isBlank()) {
                continue;
            }
            LotteryDraw draw = new LotteryDraw();
            draw.setLotteryType(LotteryType.SSQ.getCode());
            draw.setIssue(normalizeIssue(issue));
            draw.setDrawDate(parseDate(node.path("date").asText("")));
            draw.setFrontNumbers(normalizeNumberCsv(node.path("red").asText(""), ","));
            draw.setBackNumbers(normalizeNumberCsv(node.path("blue").asText(""), ","));
            draw.setSales(normalizeAmount(node.path("sales").asText("")));
            draw.setPoolMoney(normalizeAmount(node.path("poolmoney").asText("")));
            draw.setPrizeDetail(buildSsqPrizeDetail(node.path("prizegrades")));
            draw.setSource("CWL");
            draws.add(draw);
        }
        return draws;
    }

    private String buildSsqPrizeDetail(JsonNode grades) throws Exception {
        List<PrizeGradeDto> list = new ArrayList<>();
        if (grades.isArray()) {
            for (JsonNode grade : grades) {
                int type = grade.path("type").asInt(0);
                String name = SSQ_PRIZE_NAMES.get(type);
                if (name == null) {
                    continue;
                }
                list.add(PrizeGradeDto.builder()
                        .level(name)
                        .count(grade.path("typenum").asText(""))
                        .amount(grade.path("typemoney").asText(""))
                        .build());
            }
        }
        return objectMapper.writeValueAsString(list);
    }

    private List<LotteryDraw> parseDltPage(String body) throws Exception {
        List<LotteryDraw> draws = new ArrayList<>();
        JsonNode root = objectMapper.readTree(body);
        JsonNode listNode = root.path("value").path("list");
        if (!listNode.isArray()) {
            return draws;
        }
        for (JsonNode node : listNode) {
            String rawIssue = node.path("lotteryDrawNum").asText("");
            if (rawIssue.isBlank()) {
                continue;
            }
            String resultText = node.path("lotteryDrawResult").asText("");
            String[] parts = resultText.trim().split("\\s+");
            if (parts.length < LotteryType.DLT.getFrontCount() + LotteryType.DLT.getBackCount()) {
                continue;
            }
            List<Integer> front = new ArrayList<>();
            List<Integer> back = new ArrayList<>();
            for (int i = 0; i < parts.length; i++) {
                if (i < LotteryType.DLT.getFrontCount()) {
                    front.add(Integer.parseInt(parts[i]));
                } else {
                    back.add(Integer.parseInt(parts[i]));
                }
            }
            LotteryDraw draw = new LotteryDraw();
            draw.setLotteryType(LotteryType.DLT.getCode());
            draw.setIssue(normalizeIssue(rawIssue));
            draw.setDrawDate(parseDate(node.path("lotteryDrawTime").asText("")));
            draw.setFrontNumbers(lotteryRuleService.toCsv(front));
            draw.setBackNumbers(lotteryRuleService.toCsv(back));
            draw.setSales(normalizeAmount(node.path("totalSaleAmount").asText("")));
            draw.setPoolMoney(normalizeAmount(node.path("poolBalanceAfterdraw").asText("")));
            draw.setPrizeDetail(buildDltPrizeDetail(node.path("prizeLevelList")));
            draw.setSource("SPORTTERY");
            draws.add(draw);
        }
        return draws;
    }

    private String buildDltPrizeDetail(JsonNode levels) throws Exception {
        List<PrizeGradeDto> list = new ArrayList<>();
        if (levels.isArray()) {
            for (JsonNode level : levels) {
                String name = level.path("prizeLevel").asText("");
                if (name.isBlank()) {
                    continue;
                }
                list.add(PrizeGradeDto.builder()
                        .level(name)
                        .count(level.path("stakeCount").asText(""))
                        .amount(level.path("stakeAmountFormat").asText(""))
                        .build());
            }
        }
        return objectMapper.writeValueAsString(list);
    }

    private String normalizeIssue(String rawIssue) {
        String issue = rawIssue.trim();
        if (issue.length() == 5) {
            return "20" + issue;
        }
        return issue;
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(raw.substring(0, 10));
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeNumberCsv(String raw, String separator) {
        TreeSet<Integer> numbers = new TreeSet<>();
        for (String part : raw.split(separator)) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    numbers.add(Integer.parseInt(trimmed));
                } catch (NumberFormatException ignored) {
                    // 忽略非法号码
                }
            }
        }
        return lotteryRuleService.toCsv(numbers);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeAmount(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        String cleaned = trimmed.replace(",", "").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    private boolean upsert(LotteryDraw incoming) {
        LotteryDraw existing = lotteryDrawMapper.selectOne(new LambdaQueryWrapper<LotteryDraw>()
                .eq(LotteryDraw::getLotteryType, incoming.getLotteryType())
                .eq(LotteryDraw::getIssue, incoming.getIssue())
                .last("LIMIT 1"));
        if (existing != null) {
            incoming.setId(existing.getId());
            incoming.setCreateTime(existing.getCreateTime());
            lotteryDrawMapper.updateById(incoming);
            return false;
        }
        lotteryDrawMapper.insert(incoming);
        return true;
    }

    public LotteryDraw getLatestEntity(LotteryType type) {
        return lotteryDrawMapper.selectOne(new LambdaQueryWrapper<LotteryDraw>()
                .eq(LotteryDraw::getLotteryType, type.getCode())
                .orderByDesc(LotteryDraw::getIssue)
                .last("LIMIT 1"));
    }

    public LotteryDraw getByIssue(LotteryType type, String issue) {
        if (issue == null || issue.isBlank()) {
            return null;
        }
        return lotteryDrawMapper.selectOne(new LambdaQueryWrapper<LotteryDraw>()
                .eq(LotteryDraw::getLotteryType, type.getCode())
                .eq(LotteryDraw::getIssue, normalizeIssue(issue))
                .last("LIMIT 1"));
    }

    public List<LotteryDraw> getRecent(LotteryType type, int limit) {
        Page<LotteryDraw> page = new Page<>(1, Math.max(1, limit), false);
        return lotteryDrawMapper.selectPage(page, new LambdaQueryWrapper<LotteryDraw>()
                .eq(LotteryDraw::getLotteryType, type.getCode())
                .orderByDesc(LotteryDraw::getIssue)).getRecords();
    }

    public List<LotteryDraw> getAllAsc(LotteryType type) {
        return lotteryDrawMapper.selectList(new LambdaQueryWrapper<LotteryDraw>()
                .eq(LotteryDraw::getLotteryType, type.getCode())
                .orderByAsc(LotteryDraw::getIssue));
    }

    public LotteryDraw requireLatest(LotteryType type) {
        LotteryDraw draw = getLatestEntity(type);
        if (draw == null) {
            throw new BusinessException(ResultCode.LOTTERY_DRAW_NOT_FOUND);
        }
        return draw;
    }

    public LotteryDraw requireByIssue(LotteryType type, String issue) {
        LotteryDraw draw = getByIssue(type, issue);
        if (draw == null) {
            throw new BusinessException(
                    ResultCode.LOTTERY_DRAW_NOT_FOUND.getCode(),
                    type.getDisplayName() + "第 " + issue + " 期开奖结果不存在，请先同步开奖数据"
            );
        }
        return draw;
    }

    public LotteryDrawPageResponseDto pageDraws(LotteryType type, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        Page<LotteryDraw> mpPage = lotteryDrawMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<LotteryDraw>()
                        .eq(LotteryDraw::getLotteryType, type.getCode())
                        .orderByDesc(LotteryDraw::getIssue)
        );
        List<LotteryDrawResponseDto> list = new ArrayList<>();
        for (LotteryDraw draw : mpPage.getRecords()) {
            list.add(toDto(draw));
        }
        return LotteryDrawPageResponseDto.builder()
                .total(mpPage.getTotal())
                .page(mpPage.getCurrent())
                .size(mpPage.getSize())
                .pages(mpPage.getPages())
                .list(list)
                .build();
    }

    public LotteryDrawResponseDto toDto(LotteryDraw draw) {
        if (draw == null) {
            return null;
        }
        List<PrizeGradeDto> prizeDetail = new ArrayList<>();
        if (draw.getPrizeDetail() != null && !draw.getPrizeDetail().isBlank()) {
            try {
                prizeDetail = objectMapper.readValue(draw.getPrizeDetail(), new TypeReference<List<PrizeGradeDto>>() {});
            } catch (Exception ignored) {
                // 解析失败返回空列表
            }
        }
        LotteryType type = LotteryType.fromCode(draw.getLotteryType());
        return LotteryDrawResponseDto.builder()
                .id(draw.getId())
                .lotteryType(draw.getLotteryType())
                .lotteryTypeName(type.getDisplayName())
                .issue(draw.getIssue())
                .drawDate(draw.getDrawDate() != null ? draw.getDrawDate().toString() : null)
                .frontNumbers(lotteryRuleService.fromCsv(draw.getFrontNumbers()))
                .backNumbers(lotteryRuleService.fromCsv(draw.getBackNumbers()))
                .sales(draw.getSales())
                .poolMoney(draw.getPoolMoney())
                .prizeDetail(prizeDetail)
                .source(draw.getSource())
                .updateTime(draw.getUpdateTime() != null ? draw.getUpdateTime().format(DATE_TIME_FORMATTER) : null)
                .build();
    }
}
