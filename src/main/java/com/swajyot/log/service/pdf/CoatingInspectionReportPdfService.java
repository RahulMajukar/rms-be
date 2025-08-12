package com.swajyot.log.service.pdf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.swajyot.log.model.CoatingInspectionReport;
import com.swajyot.log.model.User;
import com.swajyot.log.service.UserService;

@Service
public class CoatingInspectionReportPdfService {

	@Autowired
	private UserService userService;

	private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");
	private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy, HH:mm:ss");
	private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final float BORDER_WIDTH = 0.5f;
	private static final Border SOLID_BORDER = new SolidBorder(ColorConstants.BLACK, BORDER_WIDTH);
	private static final DeviceRgb HEADER_BG_COLOR = new DeviceRgb(230, 230, 230);

	private static final float CONTENT_FONT_SIZE = 9f;
	private static final float SMALL_FONT_SIZE = 8f;

	public byte[] generatePdf(CoatingInspectionReport report, String username) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		PdfWriter writer = new PdfWriter(baos);
		PdfDocument pdf = new PdfDocument(writer);
		Document document = new Document(pdf, PageSize.A4);
		document.setMargins(15, 36, 15, 36);
		PdfFont font = PdfFontFactory.createFont(StandardFonts.HELVETICA);
		PdfFont fontBold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);

		PdfCommonComponents.addHeader(document, report, fontBold);
		addProductInfo(document, report, font, fontBold);
		addCoatingDetailsTable(document, report, font, fontBold);
		addCharacteristicsTable(document, report, font, fontBold);
		addSignatureSection(document, report, font, fontBold);
		addReviewInformationSection(document, report, font, fontBold); 
		addPageFooterToDocument(pdf, username, SMALL_FONT_SIZE, report);

		document.close();

		return baos.toByteArray();
	}

	// Helper method to get signature image for a user by full name
	private Image getSignatureImageByFullName(String fullName) {
		if (fullName == null || fullName.trim().isEmpty()) {
			return null;
		}

		try {
			// Split full name into first and last name
			String[] nameParts = fullName.trim().split("\\s+", 2);
			if (nameParts.length < 2) {
				return null; // Need both first and last name
			}

			String firstName = nameParts[0];
			String lastName = nameParts[1];

			// Get user by full name
			User user = userService.getUserByFullName(firstName, lastName);
			if (user == null || user.getSignaturePath() == null || user.getSignaturePath().isBlank()) {
				return null;
			}

			// Load signature image from file system
			Path signaturePath = Paths.get("src/main/resources/static/signatures/" + user.getSignaturePath());
			if (Files.exists(signaturePath) && Files.isReadable(signaturePath)) {
				byte[] imageBytes = Files.readAllBytes(signaturePath);
				return new Image(ImageDataFactory.create(imageBytes)).scaleToFit(100, 30);
			}
		} catch (Exception e) {
			// Log the exception if needed
			System.err.println("Error loading signature for user: " + fullName + " - " + e.getMessage());
		}

		return null;
	}

	// Enhanced method to get signature image with fallback options
	private void addSignatureToCell(Cell cell, String fullName, String signatureField, String fallbackName) {
		Image signatureImage = null;
		
		// Try to get signature by full name first
		if (fullName != null && !fullName.trim().isEmpty()) {
			signatureImage = getSignatureImageByFullName(fullName);
		}
		
		// If signature image is found, add it
		if (signatureImage != null) {
			cell.add(signatureImage);
			return;
		}
		
		// Fallback: try the old signature field approach (if exists)
		if (signatureField != null && !signatureField.isEmpty()) {
			try {
				// Assuming signatureField contains a path or identifier
				ClassPathResource resource = new ClassPathResource("static/images/" + signatureField);
				Image fallbackSignImg = new Image(ImageDataFactory.create(resource.getInputStream().readAllBytes()))
						.scaleToFit(100, 30);
				cell.add(fallbackSignImg);
				return;
			} catch (Exception e) {
				// Continue to text fallback
			}
		}
		
		// Final fallback: add name as text
		if (fallbackName != null && !fallbackName.isEmpty()) {
			cell.add(new Paragraph(fallbackName + " (signed)"));
		} else if (fullName != null && !fullName.trim().isEmpty()) {
			cell.add(new Paragraph(fullName + " (signed)"));
		}
	}

	private void addProductInfo(Document document, CoatingInspectionReport report, PdfFont font, PdfFont fontBold) {
		Table infoTable = new Table(UnitValue.createPercentArray(new float[] { 25, 25, 25, 25 }))
				.setWidth(UnitValue.createPercentValue(100)).setFontSize(CONTENT_FONT_SIZE);

		// Date and Shift row
		Cell dateLabel = new Cell().add(new Paragraph("DATE:").setFont(fontBold)).setBorder(SOLID_BORDER).setPadding(3);

		String dateStr = report.getInspectionDate() != null ? report.getInspectionDate().format(DATE_FORMATTER) : "";
		Cell dateValue = new Cell().add(new Paragraph(dateStr)).setBorder(SOLID_BORDER).setPadding(3);

		Cell shiftLabel = new Cell().add(new Paragraph("SHIFT:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell shiftValue = new Cell().add(new Paragraph(report.getShift() != null ? report.getShift() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		infoTable.addCell(dateLabel);
		infoTable.addCell(dateValue);
		infoTable.addCell(shiftLabel);
		infoTable.addCell(shiftValue);

		// Product, Variant, Line row
		Cell productLabel = new Cell().add(new Paragraph("PRODUCT:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell productValue = new Cell().add(new Paragraph(report.getProduct() != null ? report.getProduct() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		Cell variantLabel = new Cell().add(new Paragraph("VARIANT:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell variantValue = new Cell().add(new Paragraph(report.getVariant() != null ? report.getVariant() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		infoTable.addCell(productLabel);
		infoTable.addCell(productValue);
		infoTable.addCell(variantLabel);
		infoTable.addCell(variantValue);

		// Size No, Customer row
		Cell sizeNoLabel = new Cell().add(new Paragraph("SIZE NO:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell sizeNoValue = new Cell().add(new Paragraph(report.getSizeNo() != null ? report.getSizeNo() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		Cell lineNoLabel = new Cell().add(new Paragraph("LINE NO:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell lineNoValue = new Cell().add(new Paragraph(report.getLineNo() != null ? report.getLineNo() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		infoTable.addCell(sizeNoLabel);
		infoTable.addCell(sizeNoValue);
		infoTable.addCell(lineNoLabel);
		infoTable.addCell(lineNoValue);

		// Customer and Sample Size
		Cell customerLabel = new Cell().add(new Paragraph("CUSTOMER:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell customerValue = new Cell().add(new Paragraph(report.getCustomer() != null ? report.getCustomer() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		Cell sampleSizeLabel = new Cell().add(new Paragraph("SAMPLE SIZE:").setFont(fontBold)).setBorder(SOLID_BORDER)
				.setPadding(3);

		Cell sampleSizeValue = new Cell()
				.add(new Paragraph(report.getSampleSize() != null ? report.getSampleSize() : ""))
				.setBorder(SOLID_BORDER).setPadding(3);

		infoTable.addCell(customerLabel);
		infoTable.addCell(customerValue);
		infoTable.addCell(sampleSizeLabel);
		infoTable.addCell(sampleSizeValue);

		document.add(infoTable);
	}

	private void addCoatingDetailsTable(Document document, CoatingInspectionReport report, PdfFont font,
			PdfFont fontBold) {
		document.add(new Paragraph("\n").setFontSize(3));

		// Updated: Now 6 columns instead of 5
		Table table = new Table(UnitValue.createPercentArray(new float[] { 5, 25, 20, 15, 15, 20 }))
				.setWidth(UnitValue.createPercentValue(100)).setFontSize(CONTENT_FONT_SIZE);

		// Table headers
		table.addHeaderCell(new Cell().add(new Paragraph("S.No.").setFont(fontBold)).setBackgroundColor(HEADER_BG_COLOR)
				.setBorder(SOLID_BORDER).setPadding(4).setTextAlignment(TextAlignment.CENTER));

		table.addHeaderCell(new Cell().add(new Paragraph("Lacquer / Dye").setFont(fontBold))
				.setBackgroundColor(HEADER_BG_COLOR).setBorder(SOLID_BORDER).setPadding(4));

		table.addHeaderCell(new Cell().add(new Paragraph("Batch No.").setFont(fontBold))
				.setBackgroundColor(HEADER_BG_COLOR).setBorder(SOLID_BORDER).setPadding(4));

		table.addHeaderCell(new Cell().add(new Paragraph("Qty.").setFont(fontBold)).setBackgroundColor(HEADER_BG_COLOR)
				.setBorder(SOLID_BORDER).setPadding(4));

		// New Unit Column
		table.addHeaderCell(new Cell().add(new Paragraph("Unit").setFont(fontBold)).setBackgroundColor(HEADER_BG_COLOR)
				.setBorder(SOLID_BORDER).setPadding(4));

		table.addHeaderCell(new Cell().add(new Paragraph("Expiry Date").setFont(fontBold))
				.setBackgroundColor(HEADER_BG_COLOR).setBorder(SOLID_BORDER).setPadding(4));

		// Add each coating detail
		if (report.getCoatingDetails() != null && !report.getCoatingDetails().isEmpty()) {
			for (Map<String, Object> detail : report.getCoatingDetails()) {
				int id = ((Number) detail.getOrDefault("id", 0)).intValue();
				String lacquerType = (String) detail.getOrDefault("lacquerType", "");
				String batchNo = (String) detail.getOrDefault("batchNo", "");
				String quantity = (String) detail.getOrDefault("quantity", "");
				String unit = (String) detail.getOrDefault("unit", ""); // New Unit field
				String expiryDate = (String) detail.getOrDefault("expiryDate", "");

				table.addCell(new Cell().add(new Paragraph(String.valueOf(id))).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(4));

				table.addCell(new Cell().add(new Paragraph(lacquerType)).setBorder(SOLID_BORDER).setPadding(4));
				table.addCell(new Cell().add(new Paragraph(batchNo)).setBorder(SOLID_BORDER).setPadding(4));
				table.addCell(new Cell().add(new Paragraph(quantity)).setBorder(SOLID_BORDER).setPadding(4));
				table.addCell(new Cell().add(new Paragraph(unit)).setBorder(SOLID_BORDER).setPadding(4)); // New cell
				table.addCell(new Cell().add(new Paragraph(expiryDate)).setBorder(SOLID_BORDER).setPadding(4));
			}
		} else {
			// Fill 6-column empty rows if no data
			for (int i = 0; i < 5; i++) {
				for (int j = 0; j < 6; j++) {
					table.addCell(new Cell().add(new Paragraph("")).setBorder(SOLID_BORDER).setPadding(4));
				}
			}
		}

		document.add(table);
	}

	private void addCharacteristicsTable(Document document, CoatingInspectionReport report, PdfFont font,
			PdfFont fontBold) {
		document.add(new Paragraph("\n").setFontSize(5));

		Table table = new Table(UnitValue.createPercentArray(new float[] { 5, 29, 36, 30 }))
				.setWidth(UnitValue.createPercentValue(100)).setFontSize(CONTENT_FONT_SIZE);

		// Header row
		table.addHeaderCell(new Cell().add(new Paragraph("S.No.").setFont(fontBold)).setBackgroundColor(HEADER_BG_COLOR)
				.setBorder(SOLID_BORDER).setPadding(4).setTextAlignment(TextAlignment.CENTER));

		table.addHeaderCell(new Cell().add(new Paragraph("Characteristic").setFont(fontBold))
				.setBackgroundColor(HEADER_BG_COLOR).setBorder(SOLID_BORDER).setPadding(4));

		table.addHeaderCell(
				new Cell().add(new Paragraph("Observations").setFont(fontBold))
						.setBackgroundColor(HEADER_BG_COLOR).setBorder(SOLID_BORDER)
						.setTextAlignment(TextAlignment.CENTER).setPadding(4));

		table.addHeaderCell(new Cell().add(new Paragraph("Comments").setFont(fontBold))
				.setBackgroundColor(HEADER_BG_COLOR).setBorder(SOLID_BORDER).setPadding(4));

		// Predefined characteristics with their default values
		String[][] defaultCharacteristics = {
				{ "1", "Reference Sample No", report.getReferenceSampleNo() != null ? report.getReferenceSampleNo() : "", "" },
				{ "2", "Colour Shade", report.getColorShade() != null ? report.getColorShade() : "", "" },
				{ "3", "Colour Height", report.getColorHeight() != null ? report.getColorHeight() : "", "" },
				{ "4", "Any Visual defect", report.getVisualDefect() != null ? report.getVisualDefect() : "", "" },
				{ "5", "MEK Test", report.getMekTest() != null ? report.getMekTest() : "", "" },
				{ "6", "Cross Cut Test (Tape Test)", report.getCrossCutTest() != null ? report.getCrossCutTest() : "",
						"" },
				{ "7", "Coating Thickness", "", "" },
				{ "8", "Temperature", report.getTemperature() != null ? report.getTemperature() : "", "" },
				{ "9", "Viscosity", report.getViscosity() != null ? report.getViscosity() : "", "" } };

		List<Map<String, Object>> characteristics = report.getCharacteristics();

		for (int i = 0; i < defaultCharacteristics.length; i++) {
			String[] defaultRow = defaultCharacteristics[i];

			Map<String, Object> actualRow = null;
			if (characteristics != null && i < characteristics.size()) {
				actualRow = characteristics.get(i);
			}

			String sNo = defaultRow[0];
			String charName = actualRow != null ? (String) actualRow.getOrDefault("name", defaultRow[1])
					: defaultRow[1];
			String observation = actualRow != null ? (String) actualRow.getOrDefault("observation", defaultRow[2])
					: defaultRow[2];
			String comment = actualRow != null ? (String) actualRow.getOrDefault("comments", defaultRow[3])
					: defaultRow[3];

			if (i == 5) { // Special row: Coating Thickness
				String bodyObservation = report.getCoatingThicknessBody() != null ? report.getCoatingThicknessBody()
						: "";
				String bottomObservation = report.getCoatingThicknessBottom() != null
						? report.getCoatingThicknessBottom()
						: "";

				if (actualRow != null) {
					bodyObservation = (String) actualRow.getOrDefault("bodyThickness", bodyObservation);
					bottomObservation = (String) actualRow.getOrDefault("bottomThickness", bottomObservation);
				}

				table.addCell(new Cell().add(new Paragraph(sNo)).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(4));

				table.addCell(new Cell().add(new Paragraph(charName)).setBorder(SOLID_BORDER).setPadding(4));

				Table nested = new Table(UnitValue.createPercentArray(new float[] { 40, 60 }))
						.setWidth(UnitValue.createPercentValue(100));

				nested.addCell(new Cell().add(new Paragraph("Body")).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(3));
				nested.addCell(new Cell().add(new Paragraph(bodyObservation)).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(3));
				nested.addCell(new Cell().add(new Paragraph("Bottom")).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(3));
				nested.addCell(new Cell().add(new Paragraph(bottomObservation)).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(3));

				table.addCell(new Cell().add(nested).setBorder(SOLID_BORDER).setPadding(0));

				table.addCell(new Cell().add(new Paragraph(comment)).setBorder(SOLID_BORDER).setPadding(4));
			} else {
				table.addCell(new Cell().add(new Paragraph(sNo)).setTextAlignment(TextAlignment.CENTER)
						.setBorder(SOLID_BORDER).setPadding(4));
				table.addCell(new Cell().add(new Paragraph(charName)).setBorder(SOLID_BORDER).setPadding(4));
				table.addCell(new Cell().add(new Paragraph(observation)).setBorder(SOLID_BORDER).setPadding(4));
				table.addCell(new Cell().add(new Paragraph(comment)).setBorder(SOLID_BORDER).setPadding(4));
				
			}
		}

		document.add(table);
	}

	private void addSignatureSection(Document document, CoatingInspectionReport report, PdfFont font, PdfFont fontBold) {
	    document.add(new Paragraph("\n").setFontSize(5));

	    // 3 equal-width columns: 33.3% each
	    Table signatureTable = new Table(UnitValue.createPercentArray(new float[]{35,35,30}))
	        .setWidth(UnitValue.createPercentValue(100))
	        .setBorder(SOLID_BORDER)
	        .setFontSize(CONTENT_FONT_SIZE);

	    // QA Dept Row
	    Cell qaLabelCell = new Cell().add(new Paragraph("Quality Engineer:").setFont(fontBold))
	        .setBorder(SOLID_BORDER).setPadding(5);

	    Cell qaNameCell = new Cell().add(new Paragraph(report.getQaName())).setBorder(SOLID_BORDER).setPadding(5);

	    Cell qaSignCell = new Cell().setBorder(SOLID_BORDER).setPadding(5);
	    addSignatureToCell(qaSignCell, report.getQaName(), report.getQaSignature(), report.getQaName());

	    signatureTable.addCell(qaLabelCell); 
	    signatureTable.addCell(qaNameCell);
	    signatureTable.addCell(qaSignCell);

	    // Production Dept Row
	    Cell prodLabelCell = new Cell().add(new Paragraph("Shift Incharge:").setFont(fontBold))
	        .setBorder(SOLID_BORDER).setPadding(5);

	    Cell prodNameCell = new Cell().add(new Paragraph(report.getSubmittedBy())).setBorder(SOLID_BORDER).setPadding(5);

	    Cell prodSignCell = new Cell().setBorder(SOLID_BORDER).setPadding(5);
	    addSignatureToCell(prodSignCell, report.getSubmittedBy(), report.getOperatorSignature(), report.getSubmittedBy());

	    signatureTable.addCell(prodLabelCell);
	    signatureTable.addCell(prodNameCell);
	    signatureTable.addCell(prodSignCell);

	    // Approval Time Row — spans all 3 columns
	    Cell timeLabelCell = new Cell(1, 1).add(new Paragraph("Time (Final Approval):").setFont(fontBold))
	        .setBorder(SOLID_BORDER).setPadding(5);

	    Cell timeValueCell = new Cell(1, 2)  // spans the remaining 2 columns
	        .add(new Paragraph(report.getAvpapprovalTime() != null ? report.getAvpapprovalTime() : ""))
	        .setBorder(SOLID_BORDER).setPadding(5);

	    signatureTable.addCell(timeLabelCell);
	    signatureTable.addCell(timeValueCell);

	    document.add(signatureTable);
	}

	private void addReviewInformationSection(Document document, CoatingInspectionReport report, PdfFont font, PdfFont fontBold) {
		if (!hasReviewInformation(report)) return;

		document.add(new Paragraph("\n").setFontSize(5));
		document.add(new Paragraph("Review Information").setFont(fontBold).setFontSize(10));

		Table reviewTable = new Table(UnitValue.createPercentArray(new float[]{35, 65}))
				.setWidth(UnitValue.createPercentValue(100))
				.setFontSize(CONTENT_FONT_SIZE)
				.setBorder(SOLID_BORDER);

		// Submitted By with dynamic signature
		if (report.getSubmittedBy() != null && report.getSubmittedAt() != null) {
			String submittedAtStr = report.getSubmittedAt().format(DATETIME_FORMATTER);
			
			reviewTable.addCell(new Cell().add(new Paragraph("Submitted by:").setFont(fontBold)).setBorder(SOLID_BORDER).setPadding(4));
			
			Cell submittedByCell = new Cell().setBorder(SOLID_BORDER).setPadding(4);
			
			// Try to add signature image for submitted by user
			Image submittedBySignature = getSignatureImageByFullName(report.getSubmittedBy());
			if (submittedBySignature != null) {
				submittedByCell.add(new Paragraph(report.getSubmittedBy() + " on " + submittedAtStr));
//				submittedByCell.add(submittedBySignature);
			} else {
				submittedByCell.add(new Paragraph(report.getSubmittedBy() + " on " + submittedAtStr + " (signed)"));
			}
			
			reviewTable.addCell(submittedByCell);
		}

		// Reviewed By with dynamic signature
		if (report.getReviewedBy() != null && report.getReviewedAt() != null) {
			String reviewedAtStr = report.getReviewedAt().format(DATETIME_FORMATTER);
			
			reviewTable.addCell(new Cell().add(new Paragraph("Reviewed by:").setFont(fontBold)).setBorder(SOLID_BORDER).setPadding(4));
			
			Cell reviewedByCell = new Cell().setBorder(SOLID_BORDER).setPadding(4);
			
			// Try to add signature image for reviewed by user
			Image reviewedBySignature = getSignatureImageByFullName(report.getReviewedBy());
			if (reviewedBySignature != null) {
				reviewedByCell.add(new Paragraph(report.getReviewedBy() + " on " + reviewedAtStr));
//				reviewedByCell.add(reviewedBySignature);
			} else {
				reviewedByCell.add(new Paragraph(report.getReviewedBy() + " on " + reviewedAtStr + " (signed)"));
			}
			
			reviewTable.addCell(reviewedByCell);
		}

		// Comments (Optional)
		if (report.getComments() != null && !report.getComments().trim().isEmpty()) {
			reviewTable.addCell(new Cell().add(new Paragraph("Comments:").setFont(fontBold)).setBorder(SOLID_BORDER).setPadding(4));
			reviewTable.addCell(new Cell().add(new Paragraph(report.getComments())).setBorder(SOLID_BORDER).setPadding(4));
		}

		document.add(reviewTable);
	}

	private void addPageFooterToDocument(PdfDocument pdf, String username, float fontSize,
			CoatingInspectionReport report) throws IOException {
		String generatedTime = java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
		int totalPages = pdf.getNumberOfPages();
		PdfFont footerFont = PdfFontFactory.createFont(StandardFonts.HELVETICA);

		for (int i = 1; i <= totalPages; i++) {
			PdfCanvas canvas = new PdfCanvas(pdf.getPage(i));
			Rectangle pageSize = pdf.getPage(i).getPageSize();

			// Left-aligned: "Downloaded by..."
			String leftText = "Downloaded by: " + username + " on " + generatedTime;
			canvas.beginText().setFontAndSize(footerFont, fontSize).moveText(pageSize.getLeft() + 36, 20)
					.showText(leftText).endText();

			// Right-aligned: "Page X of Y"
			String rightText = "Page " + i + " of " + totalPages;
			float textWidth = footerFont.getWidth(rightText, fontSize);

			canvas.beginText().setFontAndSize(footerFont, fontSize).moveText(pageSize.getRight() - 36 - textWidth, 20)
					.showText(rightText).endText();

			canvas.release();
		}
	}

	private boolean hasReviewInformation(CoatingInspectionReport report) {
		return (report.getSubmittedBy() != null && !report.getSubmittedBy().trim().isEmpty())
				|| (report.getReviewedBy() != null && !report.getReviewedBy().trim().isEmpty())
				|| (report.getComments() != null && !report.getComments().trim().isEmpty());
	}
}