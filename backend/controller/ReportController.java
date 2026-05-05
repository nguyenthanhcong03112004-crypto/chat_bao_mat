package backend.controller;

import backend.model.Report;
import backend.repository.ReportRepository;
import java.util.List;

public class ReportController {
    private ReportRepository reportRepository;

    public ReportController() {
        this.reportRepository = new ReportRepository();
    }

    public List<Report> getAllReports() {
        return reportRepository.getAllReports();
    }

    public boolean resolveReport(int id, boolean dismissed) {
        return reportRepository.updateStatus(id, dismissed ? "dismissed" : "resolved");
    }
}
