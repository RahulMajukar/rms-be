package com.swajyot.log.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.swajyot.log.service.CoatingInspectionReportAnalyticsService;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/coating-inspection-reports/analytics")
@RequiredArgsConstructor
public class CoatingInspectionReportAnalyticsController {

    private final CoatingInspectionReportAnalyticsService analyticsService;

    /**
     * Get comprehensive analytics data for coating inspection reports
     * @param timeframe The timeframe for analysis (week, month, year)
     * @param startDate Optional start date for custom range
     * @param endDate Optional end date for custom range
     * @return Analytics data including counts, trends, and distributions
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAnalytics(
            @RequestParam(defaultValue = "month") String timeframe,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate) {
        
        Map<String, Object> analytics = analyticsService.getComprehensiveAnalytics(timeframe, startDate, endDate);
        return ResponseEntity.ok(analytics);
    }

    /**
     * Get form counts by status
     * @return Map containing counts for each status
     */
    @GetMapping("/status-counts")
    public ResponseEntity<Map<String, Object>> getStatusCounts() {
        Map<String, Object> statusCounts = analyticsService.getFormCountsByStatus();
        return ResponseEntity.ok(statusCounts);
    }

    /**
     * Get time series data for form submissions and approvals
     * @param timeframe The timeframe (week, month, year)
     * @return Time series data
     */
    @GetMapping("/time-series")
    public ResponseEntity<Map<String, Object>> getTimeSeriesData(
            @RequestParam(defaultValue = "month") String timeframe) {
        
        Map<String, Object> timeSeriesData = analyticsService.getTimeSeriesData(timeframe);
        return ResponseEntity.ok(timeSeriesData);
    }

    /**
     * Get forms distribution by product
     * @return Product-wise form distribution
     */
    @GetMapping("/by-product")
    public ResponseEntity<Map<String, Object>> getFormsByProduct() {
        Map<String, Object> productData = analyticsService.getFormsByProduct();
        return ResponseEntity.ok(productData);
    }

    /**
     * Get forms distribution by line number
     * @return Line-wise form distribution
     */
    @GetMapping("/by-line")
    public ResponseEntity<Map<String, Object>> getFormsByLine() {
        Map<String, Object> lineData = analyticsService.getFormsByLine();
        return ResponseEntity.ok(lineData);
    }

    /**
     * Get forms distribution by submitter
     * @return Submitter-wise form distribution
     */
    @GetMapping("/by-submitter")
    public ResponseEntity<Map<String, Object>> getFormsBySubmitter() {
        Map<String, Object> submitterData = analyticsService.getFormsBySubmitter();
        return ResponseEntity.ok(submitterData);
    }

    /**
     * Get approval time analysis
     * @return Approval time distribution data
     */
    @GetMapping("/approval-times")
    public ResponseEntity<Map<String, Object>> getApprovalTimeAnalysis() {
        Map<String, Object> approvalData = analyticsService.getApprovalTimeAnalysis();
        return ResponseEntity.ok(approvalData);
    }

    /**
     * Get monthly trends for the current year
     * @return Monthly trends data
     */
    @GetMapping("/monthly-trends")
    public ResponseEntity<Map<String, Object>> getMonthlyTrends() {
        Map<String, Object> monthlyTrends = analyticsService.getMonthlyTrends();
        return ResponseEntity.ok(monthlyTrends);
    }

    /**
     * Get performance metrics (approval rates, average processing time, etc.)
     * @return Performance metrics
     */
    @GetMapping("/performance-metrics")
    public ResponseEntity<Map<String, Object>> getPerformanceMetrics() {
        Map<String, Object> performanceMetrics = analyticsService.getPerformanceMetrics();
        return ResponseEntity.ok(performanceMetrics);
    }

    /**
     * Get recent activity (last 10 form activities)
     * @return Recent form activities
     */
    @GetMapping("/recent-activity")
    public ResponseEntity<Map<String, Object>> getRecentActivity() {
        Map<String, Object> recentActivity = analyticsService.getRecentActivity();
        return ResponseEntity.ok(recentActivity);
    }
}