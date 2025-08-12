package com.swajyot.log.service;

import com.swajyot.log.model.CoatingInspectionReport;
import com.swajyot.log.repository.CoatingInspectionReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CoatingInspectionReportAnalyticsService {

    private final CoatingInspectionReportRepository repository;

    /**
     * Get comprehensive analytics data
     */
    public Map<String, Object> getComprehensiveAnalytics(String timeframe, LocalDate startDate, LocalDate endDate) {
        List<CoatingInspectionReport> allReports = repository.findAll();
        
        // Filter by date range if provided
        if (startDate != null && endDate != null) {
            allReports = allReports.stream()
                    .filter(report -> report.getInspectionDate() != null)
                    .filter(report -> !report.getInspectionDate().isBefore(startDate) && 
                                    !report.getInspectionDate().isAfter(endDate))
                    .collect(Collectors.toList());
        }

        Map<String, Object> analytics = new HashMap<>();
        
        // Form counts by status
        analytics.put("formCounts", getFormCountsByStatusFromList(allReports));
        
        // Time series data
        analytics.put("timeSeriesData", generateTimeSeriesData(allReports, timeframe));
        
        // Forms by product
        analytics.put("formsByProduct", getFormsByProductFromList(allReports));
        
        // Forms by line
        analytics.put("formsByLine", getFormsByLineFromList(allReports));
        
        // Approval time analysis
        analytics.put("approvalTimeData", getApprovalTimeAnalysisFromList(allReports));
        
        // Performance metrics
        analytics.put("performanceMetrics", getPerformanceMetricsFromList(allReports));
        
        // Recent activity
        analytics.put("recentActivity", getRecentActivityFromList(allReports));
        
        analytics.put("lastUpdated", LocalDateTime.now());
        
        return analytics;
    }

    /**
     * Get form counts by status
     */
    public Map<String, Object> getFormCountsByStatus() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return getFormCountsByStatusFromList(allReports);
    }

    private Map<String, Object> getFormCountsByStatusFromList(List<CoatingInspectionReport> reports) {
        Map<String, Object> counts = new HashMap<>();
        
        long total = reports.size();
        long approved = reports.stream().filter(r -> r.getStatus() == CoatingInspectionReport.ReportStatus.APPROVED).count();
        long rejected = reports.stream().filter(r -> r.getStatus() == CoatingInspectionReport.ReportStatus.REJECTED).count();
        long pending = reports.stream().filter(r -> r.getStatus() == CoatingInspectionReport.ReportStatus.SUBMITTED).count();
        long draft = reports.stream().filter(r -> r.getStatus() == CoatingInspectionReport.ReportStatus.DRAFT).count();
        
        counts.put("total", total);
        counts.put("approved", approved);
        counts.put("rejected", rejected);
        counts.put("pending", pending);
        counts.put("draft", draft);
        
        // Calculate percentages
        if (total > 0) {
            counts.put("approvedPercentage", Math.round((approved * 100.0) / total * 10) / 10.0);
            counts.put("rejectedPercentage", Math.round((rejected * 100.0) / total * 10) / 10.0);
            counts.put("pendingPercentage", Math.round((pending * 100.0) / total * 10) / 10.0);
            counts.put("draftPercentage", Math.round((draft * 100.0) / total * 10) / 10.0);
        }
        
        return counts;
    }

    /**
     * Get time series data based on timeframe
     */
    public Map<String, Object> getTimeSeriesData(String timeframe) {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return Map.of("data", generateTimeSeriesData(allReports, timeframe));
    }

    private List<Map<String, Object>> generateTimeSeriesData(List<CoatingInspectionReport> reports, String timeframe) {
        LocalDate now = LocalDate.now();
        List<Map<String, Object>> timeSeriesData = new ArrayList<>();
        
        int periods;
        switch (timeframe.toLowerCase()) {
            case "week":
                periods = 7;
                break;
            case "year":
                periods = 12;
                break;
            case "month":
            default:
                periods = 30;
                break;
        }
        
        for (int i = 0; i < periods; i++) {
            LocalDate date;
            String name;
            
            if ("week".equals(timeframe)) {
                date = now.minusDays(periods - 1 - i);
                name = "Day " + date.getDayOfMonth();
            } else if ("year".equals(timeframe)) {
                date = now.minusMonths(periods - 1 - i);
                name = date.getMonth().toString().substring(0, 3);
            } else {
                date = now.minusDays(periods - 1 - i);
                name = "Day " + date.getDayOfMonth();
            }
            
            Map<String, Object> dataPoint = new HashMap<>();
            dataPoint.put("name", name);
            dataPoint.put("date", date.toString());
            dataPoint.put("submitted", 0);
            dataPoint.put("approved", 0);
            dataPoint.put("rejected", 0);
            
            // Count reports for this period
            for (CoatingInspectionReport report : reports) {
                if (report.getSubmittedAt() != null && isSamePeriod(report.getSubmittedAt().toLocalDate(), date, timeframe)) {
                    dataPoint.put("submitted", (Integer) dataPoint.get("submitted") + 1);
                }
                
                if (report.getReviewedAt() != null && isSamePeriod(report.getReviewedAt().toLocalDate(), date, timeframe)) {
                    if (report.getStatus() == CoatingInspectionReport.ReportStatus.APPROVED) {
                        dataPoint.put("approved", (Integer) dataPoint.get("approved") + 1);
                    } else if (report.getStatus() == CoatingInspectionReport.ReportStatus.REJECTED) {
                        dataPoint.put("rejected", (Integer) dataPoint.get("rejected") + 1);
                    }
                }
            }
            
            timeSeriesData.add(dataPoint);
        }
        
        return timeSeriesData;
    }

    private boolean isSamePeriod(LocalDate date1, LocalDate date2, String timeframe) {
        switch (timeframe.toLowerCase()) {
            case "week":
            case "month":
                return date1.equals(date2);
            case "year":
                return date1.getMonth() == date2.getMonth() && date1.getYear() == date2.getYear();
            default:
                return date1.equals(date2);
        }
    }

    /**
     * Get forms distribution by product
     */
    public Map<String, Object> getFormsByProduct() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return Map.of("data", getFormsByProductFromList(allReports));
    }

    private List<Map<String, Object>> getFormsByProductFromList(List<CoatingInspectionReport> reports) {
        Map<String, Map<String, Integer>> productGroups = new HashMap<>();
        
        for (CoatingInspectionReport report : reports) {
            String product = report.getProduct() != null ? report.getProduct() : "Unspecified";
            
            productGroups.computeIfAbsent(product, k -> {
                Map<String, Integer> counts = new HashMap<>();
                counts.put("total", 0);
                counts.put("approved", 0);
                counts.put("rejected", 0);
                counts.put("pending", 0);
                counts.put("draft", 0);
                return counts;
            });
            
            Map<String, Integer> counts = productGroups.get(product);
            counts.put("total", counts.get("total") + 1);
            
            switch (report.getStatus()) {
                case APPROVED:
                    counts.put("approved", counts.get("approved") + 1);
                    break;
                case REJECTED:
                    counts.put("rejected", counts.get("rejected") + 1);
                    break;
                case SUBMITTED:
                    counts.put("pending", counts.get("pending") + 1);
                    break;
                case DRAFT:
                    counts.put("draft", counts.get("draft") + 1);
                    break;
            }
        }
        
        return productGroups.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> productData = new HashMap<>();
                    productData.put("name", entry.getKey());
                    productData.putAll(entry.getValue());
                    
                    // Calculate approval rate
                    int approved = entry.getValue().get("approved");
                    int rejected = entry.getValue().get("rejected");
                    double approvalRate = (approved + rejected) > 0 ? 
                            (approved * 100.0) / (approved + rejected) : 0.0;
                    productData.put("approvalRate", Math.round(approvalRate * 10) / 10.0);
                    
                    return productData;
                })
                .sorted((a, b) -> Integer.compare((Integer) b.get("total"), (Integer) a.get("total")))
                .collect(Collectors.toList());
    }

    /**
     * Get forms distribution by line
     */
    public Map<String, Object> getFormsByLine() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return Map.of("data", getFormsByLineFromList(allReports));
    }

    private List<Map<String, Object>> getFormsByLineFromList(List<CoatingInspectionReport> reports) {
        Map<String, Integer> lineCounts = reports.stream()
                .collect(Collectors.groupingBy(
                        report -> report.getLineNo() != null ? report.getLineNo() : "Unspecified",
                        Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact)
                ));
        
        return lineCounts.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> lineData = new HashMap<>();
                    lineData.put("name", entry.getKey());
                    lineData.put("count", entry.getValue());
                    return lineData;
                })
                .sorted((a, b) -> Integer.compare((Integer) b.get("count"), (Integer) a.get("count")))
                .collect(Collectors.toList());
    }

    /**
     * Get forms distribution by submitter
     */
    public Map<String, Object> getFormsBySubmitter() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        
        Map<String, Integer> submitterCounts = allReports.stream()
                .filter(report -> report.getSubmittedBy() != null)
                .collect(Collectors.groupingBy(
                        CoatingInspectionReport::getSubmittedBy,
                        Collectors.collectingAndThen(Collectors.counting(), Math::toIntExact)
                ));
        
        List<Map<String, Object>> submitterData = submitterCounts.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("name", entry.getKey());
                    data.put("count", entry.getValue());
                    return data;
                })
                .sorted((a, b) -> Integer.compare((Integer) b.get("count"), (Integer) a.get("count")))
                .collect(Collectors.toList());
        
        return Map.of("data", submitterData);
    }

    /**
     * Get approval time analysis
     */
    public Map<String, Object> getApprovalTimeAnalysis() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return Map.of("data", getApprovalTimeAnalysisFromList(allReports));
    }

    private List<Map<String, Object>> getApprovalTimeAnalysisFromList(List<CoatingInspectionReport> reports) {
        List<CoatingInspectionReport> approvedReports = reports.stream()
                .filter(report -> report.getStatus() == CoatingInspectionReport.ReportStatus.APPROVED)
                .filter(report -> report.getSubmittedAt() != null && report.getReviewedAt() != null)
                .collect(Collectors.toList());
        
        Map<String, Integer> timeRanges = new LinkedHashMap<>();
        timeRanges.put("< 1 hour", 0);
        timeRanges.put("1-4 hours", 0);
        timeRanges.put("4-24 hours", 0);
        timeRanges.put("1-3 days", 0);
        timeRanges.put("> 3 days", 0);
        
        for (CoatingInspectionReport report : approvedReports) {
            long hours = ChronoUnit.HOURS.between(report.getSubmittedAt(), report.getReviewedAt());
            
            if (hours < 1) {
                timeRanges.put("< 1 hour", timeRanges.get("< 1 hour") + 1);
            } else if (hours < 4) {
                timeRanges.put("1-4 hours", timeRanges.get("1-4 hours") + 1);
            } else if (hours < 24) {
                timeRanges.put("4-24 hours", timeRanges.get("4-24 hours") + 1);
            } else if (hours < 72) {
                timeRanges.put("1-3 days", timeRanges.get("1-3 days") + 1);
            } else {
                timeRanges.put("> 3 days", timeRanges.get("> 3 days") + 1);
            }
        }
        
        return timeRanges.entrySet().stream()
                .map(entry -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("name", entry.getKey());
                    data.put("count", entry.getValue());
                    return data;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get monthly trends for current year
     */
    public Map<String, Object> getMonthlyTrends() {
        LocalDate startOfYear = LocalDate.now().withDayOfYear(1);
        LocalDate endOfYear = LocalDate.now().withDayOfYear(LocalDate.now().lengthOfYear());
        
        List<CoatingInspectionReport> yearReports = repository.findByInspectionDateBetween(startOfYear, endOfYear);
        
        return Map.of("data", generateTimeSeriesData(yearReports, "year"));
    }

    /**
     * Get performance metrics
     */
    public Map<String, Object> getPerformanceMetrics() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return getPerformanceMetricsFromList(allReports);
    }

    private Map<String, Object> getPerformanceMetricsFromList(List<CoatingInspectionReport> reports) {
        Map<String, Object> metrics = new HashMap<>();
        
        long totalReports = reports.size();
        long approvedReports = reports.stream().filter(r -> r.getStatus() == CoatingInspectionReport.ReportStatus.APPROVED).count();
        long rejectedReports = reports.stream().filter(r -> r.getStatus() == CoatingInspectionReport.ReportStatus.REJECTED).count();
        
        // Approval rate
        double approvalRate = (approvedReports + rejectedReports) > 0 ? 
                (approvedReports * 100.0) / (approvedReports + rejectedReports) : 0.0;
        metrics.put("approvalRate", Math.round(approvalRate * 10) / 10.0);
        
        // Average processing time
        List<CoatingInspectionReport> processedReports = reports.stream()
                .filter(r -> r.getSubmittedAt() != null && r.getReviewedAt() != null)
                .collect(Collectors.toList());
        
        if (!processedReports.isEmpty()) {
            double avgHours = processedReports.stream()
                    .mapToLong(r -> ChronoUnit.HOURS.between(r.getSubmittedAt(), r.getReviewedAt()))
                    .average()
                    .orElse(0.0);
            metrics.put("averageProcessingTimeHours", Math.round(avgHours * 10) / 10.0);
        } else {
            metrics.put("averageProcessingTimeHours", 0.0);
        }
        
        // Forms this month
        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        long formsThisMonth = reports.stream()
                .filter(r -> r.getInspectionDate() != null)
                .filter(r -> !r.getInspectionDate().isBefore(startOfMonth))
                .count();
        metrics.put("formsThisMonth", formsThisMonth);
        
        // Forms today
        LocalDate today = LocalDate.now();
        long formsToday = reports.stream()
                .filter(r -> r.getInspectionDate() != null)
                .filter(r -> r.getInspectionDate().equals(today))
                .count();
        metrics.put("formsToday", formsToday);
        
        return metrics;
    }

    /**
     * Get recent activity
     */
    public Map<String, Object> getRecentActivity() {
        List<CoatingInspectionReport> allReports = repository.findAll();
        return Map.of("data", getRecentActivityFromList(allReports));
    }

    private List<Map<String, Object>> getRecentActivityFromList(List<CoatingInspectionReport> reports) {
        return reports.stream()
                .filter(report -> report.getSubmittedAt() != null || report.getReviewedAt() != null)
                .sorted((a, b) -> {
                    LocalDateTime dateA = a.getReviewedAt() != null ? a.getReviewedAt() : a.getSubmittedAt();
                    LocalDateTime dateB = b.getReviewedAt() != null ? b.getReviewedAt() : b.getSubmittedAt();
                    return dateB.compareTo(dateA);
                })
                .limit(10)
                .map(report -> {
                    Map<String, Object> activity = new HashMap<>();
                    activity.put("id", report.getId());
                    activity.put("documentNo", report.getDocumentNo());
                    activity.put("product", report.getProduct());
                    activity.put("status", report.getStatus().toString());
                    activity.put("submittedBy", report.getSubmittedBy());
                    activity.put("reviewedBy", report.getReviewedBy());
                    activity.put("submittedAt", report.getSubmittedAt());
                    activity.put("reviewedAt", report.getReviewedAt());
                    
                    // Determine activity type and date
                    if (report.getReviewedAt() != null) {
                        activity.put("activityType", report.getStatus() == CoatingInspectionReport.ReportStatus.APPROVED ? "APPROVED" : "REJECTED");
                        activity.put("activityDate", report.getReviewedAt());
                        activity.put("activityBy", report.getReviewedBy());
                    } else {
                        activity.put("activityType", "SUBMITTED");
                        activity.put("activityDate", report.getSubmittedAt());
                        activity.put("activityBy", report.getSubmittedBy());
                    }
                    
                    return activity;
                })
                .collect(Collectors.toList());
    }
}