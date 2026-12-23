package net.octacomm.sample.controller;

import java.io.UnsupportedEncodingException;
import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpSession;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.support.SessionStatus;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import net.octacomm.sample.dao.mapper.ConstructionMapper;
import net.octacomm.sample.dao.mapper.DeviceMapper;
import net.octacomm.sample.dao.mapper.ExcelSignroomMapper;
import net.octacomm.sample.dao.mapper.ExtensivePileUsageMapper;
import net.octacomm.sample.dao.mapper.OriginPenetrationMapper;
import net.octacomm.sample.dao.mapper.OriginPieceMapper;
import net.octacomm.sample.dao.mapper.OriginReportMapper;
import net.octacomm.sample.dao.mapper.PenetrationMapper;
import net.octacomm.sample.dao.mapper.PieceMapper;
import net.octacomm.sample.dao.mapper.ReportMapper;
import net.octacomm.sample.dao.mapper.UserMapper;
import net.octacomm.sample.domain.Construction;
import net.octacomm.sample.domain.ConstructionSetting;
import net.octacomm.sample.domain.Device;
import net.octacomm.sample.domain.ExcelSignroom;
import net.octacomm.sample.domain.ExtensivePileUsage;
import net.octacomm.sample.domain.Penetration;
import net.octacomm.sample.domain.Piece;
import net.octacomm.sample.domain.Report;
import net.octacomm.sample.domain.ReportHistory;
import net.octacomm.sample.domain.ReportMaxCount;
import net.octacomm.sample.domain.ReportOneLine;
import net.octacomm.sample.domain.ReportParam;
import net.octacomm.sample.domain.SessionInfo;
import net.octacomm.sample.domain.UpdateReport;
import net.octacomm.sample.service.ReportHistoryService;
import net.octacomm.sample.utils.MathUtil;
import net.octacomm.sample.utils.Pagination;
import net.octacomm.sample.utils.ReportPagination;
import net.octacomm.sample.utils.Utill;

@RequestMapping("/report")
@Controller
public class ReportController{
		
	@Autowired
	private DeviceMapper deviceMapper;
	
	@Autowired
	protected PenetrationMapper penetrationMapper;
	
	@Autowired  
	protected PieceMapper pieceMapper;
	
	@Autowired
	protected OriginPenetrationMapper originPenetrationMapper;
	
	@Autowired
	protected OriginPieceMapper originPieceMapper;
	
	@Autowired
	protected ReportMapper mapper;
	
	@Autowired
	protected OriginReportMapper originReportMapper;
	
	@Autowired
	protected ConstructionMapper constructionMapper;
	
	@Autowired
	private UserMapper userMapper;

	@Autowired
	private ExcelSignroomMapper excelSignroomMapper;
	
	@Autowired
	private ExtensivePileUsageMapper extensivePileUsageMapper;

	@Autowired
	private ReportHistoryService reportHistoryService;
	
	@RequestMapping(value = "/list")
	public String list(Model model, @ModelAttribute("domainParam") ReportParam param, BindingResult result, HttpSession session) throws UnsupportedEncodingException {
		
		int totalConstruction = 0;

		int isBig = 0; 
		
		int extensivePileUsage = 0;
		
		final int requestConstructionIdx = param.getConstructionIdx();
		isBig = mapper.isBigAllReports(param, (int) param.getConstructionIdx());
		
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx((int) param.getConstructionIdx());
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
		
		param.setRole((int) session.getAttribute("role"));
		
		param.setConstructionIdx((int) session.getAttribute("constructionIdx"));
		
		Construction targetCon = constructionMapper.get(requestConstructionIdx);
		
		Construction con = constructionMapper.get((int) session.getAttribute("constructionIdx"));
		
		int totalCount = mapper.getCountByParam(param);
		
		System.err.println("Total Count : {}" +  totalCount);
	  
		ReportPagination page;
		
		if (param.getPageSize() > 0 && param.getPageGroupSize() > 0) {
			page = new ReportPagination(param.getPageSize(), param.getPageGroupSize(), totalCount, param.getCurrentPage());
		} else {
			page = new ReportPagination(totalCount, param.getCurrentPage());
		}
		
		Device device = deviceMapper.get(param.getId());
		
		totalConstruction = mapper.getCount(param);
		
		List<ReportOneLine> domainList = extensivePileUsage == 0 ? mapper.getReportOneLineListByParam(page.getStartRow(), page.getPageSize(), param) : mapper.getReportOneLineExtensivePileUsageListByParam(page.getStartRow(), page.getPageSize(), param);
		List<ReportOneLine> summaryList = extensivePileUsage == 0
				? mapper.getReportOneLineListByParam(0, Integer.MAX_VALUE, param)
				: mapper.getReportOneLineExtensivePileUsageListByParam(0, Integer.MAX_VALUE, param);
		if (param.getDuplicateFilter() != null && !param.getDuplicateFilter().trim().isEmpty()) {
			List<ReportOneLine> allReports = extensivePileUsage == 0
					? mapper.getReportOneLineListByParam(0, Integer.MAX_VALUE, param)
					: mapper.getReportOneLineExtensivePileUsageListByParam(0, Integer.MAX_VALUE, param);
			String[] filters = param.getDuplicateFilter().split(",");
			List<ReportOneLine> filtered = new ArrayList<ReportOneLine>();
			for (ReportOneLine report : allReports) {
				if (report.getDeviceIdx() != param.getId()) continue;
				for (String filter : filters) {
					if (("lampOn-b".equals(filter) && report.getDuplicated() > 1) || ("lampOn-p".equals(filter) && report.getTotalDuplicated() > 1 && report.getDuplicated() <= 1) || ("lampOn-o".equals(filter) && isManagedStandardExceeded(report)) || ("lampOn-l".equals(filter) && isNotPenetrated(report, isBig > 0))) { filtered.add(report); break; }
				}
			}
			totalCount = filtered.size();
			page = new ReportPagination(totalCount, param.getCurrentPage());
			int from = Math.min(page.getStartRow(), filtered.size());
			int to = Math.min(from + page.getPageSize(), filtered.size());
			domainList = filtered.subList(from, to);
			summaryList = filtered;
		}
		
		int rownum = (totalCount + 1) - page.getStartRow();
		
		for (int i = 0; i < domainList.size(); i++) {
			domainList.get(i).setRownum(rownum = rownum - 1);
		}
		
		try {
			if((int) session.getAttribute("role") == 3) {
				model.addAttribute("longCalYn", targetCon.getLongCalYn());
				model.addAttribute("originDataYn", targetCon.getOriginDataYn());
				model.addAttribute("ubcYn", targetCon.getUbcYn());
				model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
			}else {
				model.addAttribute("longCalYn", con.getLongCalYn());
				model.addAttribute("originDataYn", con.getOriginDataYn());
				model.addAttribute("ubcYn", con.getUbcYn());
				model.addAttribute("showPdfYn", con.getShowPdfYn());
			}
		}catch (Exception e) {
			model.addAttribute("longCalYn", 0);
			model.addAttribute("originDataYn", 0);
			model.addAttribute("ubcYn", 0);
			model.addAttribute("showPdfYn", 0);
		}

		// 엑셀 출력은 기본적으로 노출(기존 동작 유지). settingRequired 현장만 권한으로 제어한다.
		model.addAttribute("useExcel", true);

		// settingRequired 현장(TB_CONSTRUCTION_SETTING_CONFIG.APPLY_FROM_DATE 이후 등록)은
		// 옛 TB_CONSTRUCTION 플래그(longCalYn/ubcYn/originDataYn/showPdfYn)를 무시하고 권한 설정을 따른다.
		Boolean settingRequired = (Boolean) session.getAttribute("settingRequired");
		ConstructionSetting cs = (ConstructionSetting) session.getAttribute("constructionSetting");
		if (Boolean.TRUE.equals(settingRequired) && cs != null) {
			boolean admin = Boolean.TRUE.equals(session.getAttribute("isHiddenManager"));
			model.addAttribute("longCalYn",    (admin ? cs.isUseAdminReportTime() : cs.isUseGuestReportTime()) ? 1 : 0);
			model.addAttribute("ubcYn",         (admin ? cs.isUseAdminUbc()        : cs.isUseGuestUbc())        ? 1 : 0);
			model.addAttribute("originDataYn",  (admin ? cs.isUseAdminOriginData() : cs.isUseGuestOriginData()) ? 1 : 0);
			model.addAttribute("showPdfYn",     (admin ? cs.isUseAdminPdf()        : cs.isUseGuestPdf())        ? 1 : 0);
			model.addAttribute("useExcel",      (admin ? cs.isUseAdminExcel()      : cs.isUseGuestExcel()));
		}

		model.addAttribute("totalConstruction", totalConstruction);
		model.addAttribute("device", device);
		model.addAttribute("param", param);
		model.addAttribute("page", page);
		model.addAttribute("domainList", domainList);
		model.addAttribute("summaryList", summaryList);
		model.addAttribute("isBig", isBig);
		model.addAttribute("extensivePileUsage", extensivePileUsage);
		addOptionalColumnFlags(model, domainList);
		
		return "report/listMultiOneLine";
	}

	private boolean isManagedStandardExceeded(ReportOneLine report) {
		try { return Double.parseDouble(report.getManagedStandard()) < Double.parseDouble(report.getAvgPenetrationValue()); } catch (Exception e) { return false; }
	}

	private boolean isNotPenetrated(ReportOneLine report, boolean bigReport) {
		String[] values = bigReport
				? new String[] { report.getPeOne(), report.getPeTwo(), report.getPeThree(), report.getPeFour(), report.getPeFive(), report.getPeSix(), report.getPeSeven(), report.getPeEight(), report.getPeNine(), report.getPeTen() }
				: new String[] { report.getPeOne(), report.getPeTwo(), report.getPeThree(), report.getPeFour(), report.getPeFive() };
		for (String value : values) {
			if (value == null || value.trim().isEmpty() || "0".equals(value.trim()) || "0.0".equals(value.trim()) || "null".equalsIgnoreCase(value.trim())) {
				return true;
			}
		}
		return false;
	}

	@RequestMapping(value = "/history/list", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> historyList(
			@RequestParam("deviceIdx") int deviceIdx,
			@RequestParam(value = "workDate", required = false) String workDate,
			@RequestParam(value = "page", defaultValue = "1") int requestedPage,
			HttpSession session) {
		final int pageSize = 5;
		Map<String, Object> response = new LinkedHashMap<String, Object>();

		Device device = deviceMapper.get(deviceIdx);
		if (device == null || !isDeviceAccessible(device, session)) {
			response.put("items", new ArrayList<Map<String, Object>>());
			response.put("currentPage", 1);
			response.put("pageSize", pageSize);
			response.put("totalCount", 0);
			response.put("totalPages", 0);
			return response;
		}

		int totalCount = reportHistoryService.countByDeviceAndDate(deviceIdx, workDate);
		int totalPages = totalCount == 0 ? 0 : (totalCount + pageSize - 1) / pageSize;
		int currentPage = Math.max(1, requestedPage);
		if (totalPages > 0 && currentPage > totalPages) {
			currentPage = totalPages;
		}

		List<ReportHistory> histories = reportHistoryService.findPageByDeviceAndDate(
				deviceIdx, workDate, (currentPage - 1) * pageSize, pageSize);
		List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
		for (ReportHistory history : histories) {
			Map<String, Object> item = new LinkedHashMap<String, Object>();
			item.put("id", history.getId());
			item.put("modifiedAt", history.getModifiedAt());
			item.put("userId", history.getUserId());
			item.put("modifierLabel", historyModifierLabel(history.getUserId()));
			item.put("status", history.getStatus());
			item.put("statusLabel", historyStatusLabel(history.getStatus()));
			item.put("pileNo", history.getPileNo());
			item.put("changeSummary", history.getChangeSummary());
			item.put("changeCount", history.getChangeCount());
			items.add(item);
		}

		response.put("items", items);
		response.put("currentPage", currentPage);
		response.put("pageSize", pageSize);
		response.put("totalCount", totalCount);
		response.put("totalPages", totalPages);
		return response;
	}

	@RequestMapping(value = "/history/download/excel", method = RequestMethod.GET)
	public void downloadHistoryExcel(
			@RequestParam("deviceIdx") int deviceIdx,
			@RequestParam(value = "workDate", required = false) String workDate,
			HttpSession session,
			HttpServletResponse response) throws IOException {
		Device device = deviceMapper.get(deviceIdx);
		if (device == null || !isDeviceAccessible(device, session)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		int totalCount = reportHistoryService.countByDeviceAndDate(deviceIdx, workDate);
		final int pageSize = 500;
		List<ReportHistory> histories = new ArrayList<ReportHistory>();
		for (int startRow = 0; startRow < totalCount; startRow += pageSize) {
			histories.addAll(reportHistoryService.findPageByDeviceAndDate(
					deviceIdx, workDate, startRow, pageSize));
		}

		String fileName = "수정이력_" + device.getMachineNumber() + ".xlsx";
		String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");
		response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
		response.setHeader("Content-Disposition", "attachment; filename=history.xlsx; filename*=UTF-8''" + encodedFileName);

		Workbook workbook = new XSSFWorkbook();
		try {
			Sheet sheet = workbook.createSheet("수정이력");
			String[] headers = {"변경일시", "작업유형", "파일번호", "수정자", "변경항목", "변경 전", "변경 후"};
			Row header = sheet.createRow(0);
			for (int i = 0; i < headers.length; i++) {
				header.createCell(i).setCellValue(headers[i]);
			}
			sheet.createFreezePane(0, 1);

			int rowIndex = 1;
			for (ReportHistory history : histories) {
				List<Map<String, String>> changes = new ArrayList<Map<String, String>>();
				for (Map<String, String> change : reportHistoryService.findChanges(history.getId())) {
					if (!"true".equals(change.get("automatic"))
							&& !isHistoryExcelExcludedField(change.get("fieldName"))) {
						changes.add(change);
					}
				}
				if (changes.isEmpty()) {
					continue;
				}
				for (Map<String, String> change : changes) {
					Row row = sheet.createRow(rowIndex++);
					row.createCell(0).setCellValue(history.getModifiedAt() == null ? "" : history.getModifiedAt());
					row.createCell(1).setCellValue(historyStatusLabel(history.getStatus()));
					row.createCell(2).setCellValue(history.getPileNo() == null ? "" : history.getPileNo());
					row.createCell(3).setCellValue(historyModifierLabel(history.getUserId()));
					row.createCell(4).setCellValue(change.get("fieldName") == null ? "" : change.get("fieldName"));
					row.createCell(5).setCellValue(change.get("beforeValue") == null ? "" : change.get("beforeValue"));
					row.createCell(6).setCellValue(change.get("afterValue") == null ? "" : change.get("afterValue"));
				}
			}
			for (int i = 0; i < headers.length; i++) {
				sheet.autoSizeColumn(i);
				sheet.setColumnWidth(i, Math.min(sheet.getColumnWidth(i) + 512, 12000));
			}
			workbook.write(response.getOutputStream());
		} finally {
			workbook.close();
		}
	}

	private boolean isHistoryExcelExcludedField(String fieldName) {
		return "직타깊이".equals(fieldName)
				|| "전석층천공".equals(fieldName)
				|| "토사천공".equals(fieldName)
				|| "극한지지력".equals(fieldName);
	}

	@RequestMapping(value = "/history/detail", method = RequestMethod.GET)
	@ResponseBody
	public Map<String, Object> historyDetail(
			@RequestParam("deviceIdx") int deviceIdx,
			@RequestParam("historyId") long historyId,
			HttpSession session) {
		Map<String, Object> response = new LinkedHashMap<String, Object>();
		ReportHistory history = reportHistoryService.findById(historyId);
		// historyList와 동일하게 "현재" 소속 기기(R.deviceIdx) 기준으로 맞춰야 한다.
		// 스냅샷 당시 deviceIdx(history.getDeviceIdx())로 비교하면 기기 이관된 리포트의
		// 과거 이력은 목록엔 보이는데 상세는 열리지 않는 불일치가 생긴다.
		Report report = history == null ? null : mapper.get(history.getReportId());
		Device device = report == null ? null : deviceMapper.get(report.getDeviceIdx());
		if (history == null || report == null || report.getDeviceIdx() != deviceIdx
				|| device == null || !isDeviceAccessible(device, session)) {
			response.put("success", false);
			response.put("message", "수정 이력을 찾을 수 없습니다.");
			response.put("changes", new ArrayList<Map<String, String>>());
			return response;
		}

		response.put("success", true);
		response.put("modifiedAt", history.getModifiedAt());
		response.put("userId", history.getUserId());
		response.put("modifierLabel", historyModifierLabel(history.getUserId()));
		response.put("status", history.getStatus());
		response.put("statusLabel", historyStatusLabel(history.getStatus()));
		response.put("changes", reportHistoryService.findChanges(historyId));
		return response;
	}

	// 기록지 이력 팝업(role별 데이터 접근범위)에서만 쓰는 경량 체크.
	// role 0(시스템관리자)은 전체 허용, 그 외는 세션에 저장된 자신의
	// constructionIdx/groupIdx/fcIdx가 기기의 소속과 일치할 때만 허용한다.
	private boolean isDeviceAccessible(Device device, HttpSession session) {
		Object roleAttr = session.getAttribute("role");
		if (roleAttr == null) {
			return false;
		}
		int role = (int) roleAttr;
		if (role == 0) {
			return true;
		} else if (role == 1) {
			Object constructionIdx = session.getAttribute("constructionIdx");
			return constructionIdx != null && device.getConstructionIdx() == (int) constructionIdx;
		} else if (role == 2) {
			Object groupIdx = session.getAttribute("groupIdx");
			return groupIdx != null && device.getGroupIdx() == (int) groupIdx;
		} else if (role == 3) {
			Object fcIdx = session.getAttribute("fcIdx");
			return fcIdx != null && device.getFcIdx() == (int) fcIdx;
		}
		return false;
	}

	private String historyStatusLabel(String status) {
		if (ReportHistoryService.STATUS_DELETE.equals(status)) {
			return "삭제";
		}
		if (ReportHistoryService.STATUS_RESTORE.equals(status)) {
			return "복구";
		}
		return "수정";
	}

	// 이력의 userId로 로그인 계정 name을 조회해 표시
	private String historyModifierLabel(String userId) {
		if (userId == null || userId.trim().isEmpty()) {
			return "";
		}
		Construction userParam = new Construction();
		userParam.setUserId(userId);
		Construction user = userMapper.getUser(userParam);
		if (user != null && user.getName() != null && !user.getName().trim().isEmpty()) {
			return user.getName();
		}
		return userId;
	}

	/**
	 * 항타기종류/상부RPM은 신규 앱(V2 이상)만 보내는 항목이라, 목록(또는 엑셀 대상) 전체에
	 * 값이 하나도 없으면 화면/엑셀에서 해당 컬럼 자체를 숨기기 위한 플래그를 계산해서 모델에 추가한다.
	 */
	private void addOptionalColumnFlags(Model model, List<ReportOneLine> domainList) {
		boolean hasMachineType = false;
		boolean hasTopRpm = false;
		for (ReportOneLine domain : domainList) {
			if (!hasMachineType && domain.getMachineType() != null && !domain.getMachineType().trim().isEmpty()) {
				hasMachineType = true;
			}
			if (!hasTopRpm && domain.getTopRpm() != null && !domain.getTopRpm().trim().isEmpty()) {
				hasTopRpm = true;
			}
			if (hasMachineType && hasTopRpm) {
				break;
			}
		}
		model.addAttribute("hasMachineType", hasMachineType);
		model.addAttribute("hasTopRpm", hasTopRpm);
	}

	private void enablePreciseGongSacForTargetDevice(List<ReportOneLine> domainList, int constructionIdx) {
		if ((constructionIdx != 2047 && constructionIdx != 2242) || domainList == null) {
			return;
		}
		for (ReportOneLine domain : domainList) {
			if (constructionIdx == 2242 || domain.getDeviceIdx() == 3484) {
				domain.setPreciseStoredGongSac(true);
			}
		}
	}

	/**
	 * settingRequired 현장은 옛 TB_CONSTRUCTION 플래그(longCalYn/ubcYn/originDataYn/showPdfYn) 대신
	 * 권한 설정(관리자=보안코드 useAdmin*, 게스트=일반 useGuest*)을 따르도록 모델값을 덮어쓴다.
	 * 엑셀 출력 등 longCalYn(기록지 시간)/ubcYn(극한지지력)을 쓰는 모든 화면에서 호출.
	 */
	private void overrideReportFlagsBySetting(Model model, HttpSession session) {
		Boolean settingRequired = (Boolean) session.getAttribute("settingRequired");
		ConstructionSetting cs = (ConstructionSetting) session.getAttribute("constructionSetting");
		if (Boolean.TRUE.equals(settingRequired) && cs != null) {
			boolean admin = Boolean.TRUE.equals(session.getAttribute("isHiddenManager"));
			model.addAttribute("longCalYn",    (admin ? cs.isUseAdminReportTime() : cs.isUseGuestReportTime()) ? 1 : 0);
			model.addAttribute("ubcYn",         (admin ? cs.isUseAdminUbc()        : cs.isUseGuestUbc())        ? 1 : 0);
			model.addAttribute("originDataYn",  (admin ? cs.isUseAdminOriginData() : cs.isUseGuestOriginData()) ? 1 : 0);
			model.addAttribute("showPdfYn",     (admin ? cs.isUseAdminPdf()        : cs.isUseGuestPdf())        ? 1 : 0);
		}
	}

	@RequestMapping(value = "/origin/list")
	public String originList(Model model, @ModelAttribute("domainParam") ReportParam param, BindingResult result, HttpSession session) throws UnsupportedEncodingException {
		
		int totalConstruction = 0;

		boolean isBig = false; 
		
		System.err.println("Search Param : {}" +  param); 
		
		Construction targetCon = constructionMapper.get((int) param.getConstructionIdx());
		
		System.err.println("targetCon : " + targetCon);
		param.setRole((int) session.getAttribute("role"));
		param.setConstructionIdx((int) session.getAttribute("constructionIdx"));
		
		Construction con = constructionMapper.get((int) session.getAttribute("constructionIdx"));
		System.err.println("mycon : " + con);
		int totalCount = originReportMapper.getCountByParam(param);
		
		System.err.println("Total Count : {}" +  totalCount);
	  
		Pagination page;
		
		if (param.getPageSize() > 0 && param.getPageGroupSize() > 0) {
			page = new Pagination(param.getPageSize(), param.getPageGroupSize(), totalCount, param.getCurrentPage());
		} else {
			page = new Pagination(totalCount, param.getCurrentPage());
		}
		Device device = deviceMapper.get(param.getId());
		
		totalConstruction = originReportMapper.getCount(param);
		
		List<Report> domainList = originReportMapper.getListByParam(page.getStartRow(), page.getPageSize(), param);
		int rownum = (totalCount + 1) - page.getStartRow();
		
		for (int i = 0; i < domainList.size(); i++) {
			
			domainList.get(i).setRownum(rownum = rownum - 1);
			domainList.get(i).setPiece(originPieceMapper.getListByReportIdx(domainList.get(i).getId()));
			List<Penetration> penetrationsList =  originPenetrationMapper.getListByReportIdx(domainList.get(i).getId());
			System.err.println("penetrationsList.size() : " + penetrationsList.size());
			if(penetrationsList.size() > 5) {
				isBig = true;
			}
			domainList.get(i).setPenetrations(penetrationsList);
		}
		try {
			if((int) session.getAttribute("role") == 3) {
				model.addAttribute("longCalYn", targetCon.getLongCalYn());
				model.addAttribute("originDataYn", targetCon.getOriginDataYn());
				model.addAttribute("ubcYn", targetCon.getUbcYn());
				model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
			} else {
				model.addAttribute("longCalYn", con.getLongCalYn());
				model.addAttribute("originDataYn", con.getOriginDataYn());
				model.addAttribute("ubcYn", con.getUbcYn());
				model.addAttribute("showPdfYn", con.getShowPdfYn());
			}
		}catch (Exception e) {
			model.addAttribute("longCalYn", 0);
			model.addAttribute("originDataYn", 0);
			model.addAttribute("ubcYn", 0);
			model.addAttribute("showPdfYn", 0);
		}
		model.addAttribute("totalConstruction", totalConstruction);
		model.addAttribute("device", device);
		model.addAttribute("param", param);
		model.addAttribute("page", page);		
		model.addAttribute("domainList", domainList);
		model.addAttribute("isBig", isBig);

		// 엑셀 출력은 기본 노출(기존 동작 유지). settingRequired 현장만 권한 설정(엑셀 사용)으로 제어한다.
		model.addAttribute("useExcel", true);
		Boolean settingRequired = (Boolean) session.getAttribute("settingRequired");
		ConstructionSetting cs = (ConstructionSetting) session.getAttribute("constructionSetting");
		if (Boolean.TRUE.equals(settingRequired) && cs != null) {
			boolean admin = Boolean.TRUE.equals(session.getAttribute("isHiddenManager"));
			model.addAttribute("useExcel", admin ? cs.isUseAdminExcel() : cs.isUseGuestExcel());
		}

		return "report/origin/listMulti";
		
	}
	
	@ModelAttribute
	public void setActiveMenu(Model model, HttpSession session) {
		int role = (Integer) session.getAttribute("role");
		if(role > 0) {
			model.addAttribute("menuIndex", 1);
		}else{
			model.addAttribute("menuIndex", 2);
		}
	}
	
	//원본기록지 다운로드 XXXXXhttp://localhost:8080/web-template-mybatis/report/origin/download/excel?constructionIdx=812
	//All 총작업은 없음.  XXXXX
	@RequestMapping(value = "/origin/download/excel")
	public String originDownLoadExcel(Model model, @ModelAttribute("domainParam") ReportParam param, BindingResult result, HttpSession session) {
		
		boolean isBig = false; 
		int role = (int) session.getAttribute("role");
		//int constructionIdx = (int) session.getAttribute("constructionIdx");
		int constructionIdx = 0;
		if(role == 0) {
			//슈퍼관리자
			constructionIdx = param.getConstructionIdx();
		}else if(role == 1) {
			//일반협력사
			constructionIdx = (int) session.getAttribute("constructionIdx");
		}else if(role == 2) {
			//시공사
			constructionIdx = param.getConstructionIdx();
		}else if(role == 3) {
			//가맹점
			constructionIdx = param.getConstructionIdx();
		}
		
		boolean isHiddenManager  = (boolean) session.getAttribute("isHiddenManager");
		// settingRequired 현장은 엑셀 뷰의 isHiddenManager 게이트를 통과시켜 권한(ubcYn/longCalYn)대로 표시. 구 현장은 미적용.
		if (Boolean.TRUE.equals(session.getAttribute("settingRequired"))) {
			isHiddenManager = true;
		}
		Construction targetCon = constructionMapper.get(param.getConstructionIdx());
		
		List<ExcelSignroom> signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(constructionIdx);
		
		Construction con = constructionMapper.get(constructionIdx);
		List<Report> domainList;
		if(param.getConstructionIdx() > 0) {
			domainList = originReportMapper.getListByParamExcel(param);
		}else {
			domainList = new ArrayList<Report>();
		}
		
		ReportMaxCount cnt =  originReportMapper.getMaxCount();
		if((cnt.getCnt() + 100) < domainList.size()) {
			domainList = new ArrayList<Report>();
		}
		
		for (Report d : domainList) {
			d.setPiece(originPieceMapper.getListByReportIdx(d.getId()));
			List<Penetration> penetrationsList =  originPenetrationMapper.getListByReportIdx(d.getId());
			d.setPenetrations(penetrationsList);
			if(penetrationsList.size() > 5) {
				isBig = true;
			}
		}
		try {
			if((int) session.getAttribute("role") == 3) {
				model.addAttribute("longCalYn", targetCon.getLongCalYn());
				model.addAttribute("originDataYn", targetCon.getOriginDataYn());
				model.addAttribute("ubcYn", targetCon.getUbcYn());
				model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
			}else {
				model.addAttribute("longCalYn", con.getLongCalYn());
				model.addAttribute("originDataYn", con.getOriginDataYn());
				model.addAttribute("ubcYn", con.getUbcYn());
				model.addAttribute("showPdfYn", con.getShowPdfYn());
			}
		}catch (Exception e) {
			model.addAttribute("longCalYn", 0);
			model.addAttribute("originDataYn", 0);
			model.addAttribute("ubcYn", 0);
			model.addAttribute("showPdfYn", 0);
		}
		model.addAttribute("domainList", domainList);
		overrideReportFlagsBySetting(model, session);
		model.addAttribute("role", role);
		model.addAttribute("isHiddenManager", isHiddenManager);
		model.addAttribute("signRoomList", signRoomList);
		model.addAttribute("constructionIdx", constructionIdx);
		if(isBig) {
			if(constructionIdx == 645) {
				System.err.println("reportTenJh");
				System.err.println("reportTenJh");
				return "reportTenJh";
			}
			System.err.println("reportTen");
			System.err.println("reportTen");
			return "reportTen";
		}
		
		if(constructionIdx == 645) {
			System.err.println("reportFiveJh");
			System.err.println("reportFiveJh");
			return "reportFiveJh";
		}
		System.err.println("reportFive");
		System.err.println("reportFive");
		return "reportFive";
	}
	
	//일일 기록지 다운로드
	@RequestMapping(value = "/download/excel")
	public String downLoadExcel(Model model, @ModelAttribute("domainParam") ReportParam param, BindingResult result, HttpSession session) {
		
		System.err.println("/download/excel");
		
		int isBig = 0; 
		int role = (int) session.getAttribute("role");
		int extensivePileUsage = 0;
		//int constructionIdx = (int) session.getAttribute("constructionIdx");
		int constructionIdx = 0;
		boolean isHiddenManager  = (boolean) session.getAttribute("isHiddenManager");
		// settingRequired 현장은 엑셀 뷰의 isHiddenManager 게이트를 통과시켜 권한(ubcYn/longCalYn)대로 표시. 구 현장은 미적용.
		if (Boolean.TRUE.equals(session.getAttribute("settingRequired"))) {
			isHiddenManager = true;
		}
		
		List<ReportOneLine> domainList;
		isBig = mapper.isBigAllReports(param, param.getConstructionIdx());
		Construction targetCon = constructionMapper.get(param.getConstructionIdx());
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx(param.getConstructionIdx());
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
		
		
		List<ExcelSignroom> signRoomList = null;
		String constructionName =  null;
		
		if(role == 0) {
			//슈퍼관리자
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
			constructionName = constructionMapper.getFullNameByConstruction(param.getConstructionIdx(),role).getName();
			constructionIdx = param.getConstructionIdx();
			if(constructionIdx == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}else if(role == 1) {
			//일반협력사
			constructionIdx = (int) session.getAttribute("constructionIdx");
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(constructionIdx);
			constructionName = constructionMapper.getFullNameByConstruction(constructionIdx, role).getName();
			if(constructionIdx == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}else if(role == 2) {
			//시공사
			constructionIdx = param.getConstructionIdx();
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
			constructionName = constructionMapper.getFullNameByConstruction(param.getConstructionIdx(),role).getName();
			if(constructionIdx == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}else if(role == 3) {
			//가맹점
			constructionIdx = param.getConstructionIdx();
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
			constructionName = constructionMapper.getFullNameByConstruction(param.getConstructionIdx(),role).getName();
			if(constructionIdx == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}
		
		System.err.println("constructionName : " + constructionName);
		
		if(isBig > 0) {
			Construction con = constructionMapper.get(constructionIdx);
			if(param.getConstructionIdx() > 0) {
				domainList = extensivePileUsage > 0 ? mapper.getListByParamExtensivePileUsageExcelTen(param) : mapper.getListByParamExcelTen(param);
			}else {
				domainList = new ArrayList<ReportOneLine>();
			}
			enablePreciseGongSacForTargetDevice(domainList, param.getConstructionIdx());
			addOptionalColumnFlags(model, domainList);
			try {
				if((int) session.getAttribute("role") == 3) {
					model.addAttribute("longCalYn", targetCon.getLongCalYn());
					model.addAttribute("originDataYn", targetCon.getOriginDataYn());
					model.addAttribute("ubcYn", targetCon.getUbcYn());
					model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
				}else {
					model.addAttribute("longCalYn", con.getLongCalYn());
					model.addAttribute("originDataYn", con.getOriginDataYn());
					model.addAttribute("ubcYn", con.getUbcYn());
					model.addAttribute("showPdfYn", con.getShowPdfYn());
				}
			}catch (Exception e) {
				model.addAttribute("longCalYn", 0);
				model.addAttribute("originDataYn", 0);
				model.addAttribute("ubcYn", 0);
				model.addAttribute("showPdfYn", 0);
			}
			
			overrideReportFlagsBySetting(model, session);
			model.addAttribute("role", role);
			model.addAttribute("isHiddenManager", isHiddenManager);
			model.addAttribute("domainList", domainList);
			model.addAttribute("constructionIdx", constructionIdx);
			model.addAttribute("param", param);
			model.addAttribute("signRoomList", signRoomList);
			model.addAttribute("constructionName", constructionName);
			model.addAttribute("extensivePileUsage", extensivePileUsage);
			
			if(constructionIdx == 645) {
				System.err.println("reportTenAllJh");
				System.err.println("reportTenAllJh");
				return "reportTenAllJh";
			}
			
			if(constructionIdx == 1269 || param.getConstructionIdx() == 1269) {
				System.err.println("reportTenAllFor1269");
				System.err.println("reportTenAllFor1269");
				return "reportTenAllFor1269";
			}
			
			if(extensivePileUsage > 0) {
				System.err.println("reportTenAllFor1338");
				System.err.println("reportTenAllFor1338");
				return "reportTenAllFor1338";
			}
			
			System.err.println("reportTenAll");
			System.err.println("reportTenAll");
			return "reportTenAll";
		}
		Construction con = constructionMapper.get(constructionIdx);
		if(param.getConstructionIdx() > 0) {
			domainList = extensivePileUsage > 0 ? mapper.getListByParamExtensivePileUsageExcelFive(param) : mapper.getListByParamExcelFive(param);
		}else {
			domainList = new ArrayList<ReportOneLine>();
		}
		enablePreciseGongSacForTargetDevice(domainList, param.getConstructionIdx());
		addOptionalColumnFlags(model, domainList);
		try {
			if((int) session.getAttribute("role") == 3) {
				model.addAttribute("longCalYn", targetCon.getLongCalYn());
				model.addAttribute("originDataYn", targetCon.getOriginDataYn());
				model.addAttribute("ubcYn", targetCon.getUbcYn());
				model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
			}else {
				model.addAttribute("longCalYn", con.getLongCalYn());
				model.addAttribute("originDataYn", con.getOriginDataYn());
				model.addAttribute("ubcYn", con.getUbcYn());
				model.addAttribute("showPdfYn", con.getShowPdfYn());
			}
		}catch (Exception e) {
			model.addAttribute("longCalYn", 0);
			model.addAttribute("originDataYn", 0);
			model.addAttribute("ubcYn", 0);
			model.addAttribute("showPdfYn", 0);
		}
		
		overrideReportFlagsBySetting(model, session);
		model.addAttribute("role", role);
		model.addAttribute("domainList", domainList);
		model.addAttribute("isHiddenManager", isHiddenManager);
		model.addAttribute("constructionIdx", constructionIdx);
		model.addAttribute("param", param);
		model.addAttribute("signRoomList", signRoomList);
		model.addAttribute("constructionName", constructionName);
		model.addAttribute("extensivePileUsage", extensivePileUsage);
		
		if(constructionIdx == 645) {
			System.err.println("reportFiveAllJh");
			System.err.println("reportFiveAllJh");
			return "reportFiveAllJh";
		}
		
		if(constructionIdx == 1082 || param.getConstructionIdx() == 1082) {
			System.err.println("reportFiveAllBy");
			System.err.println("reportFiveAllBy");
			return "reportFiveAllBy";
		}
		
		if(constructionIdx == 1269 || param.getConstructionIdx() == 1269) {
			System.err.println("reportFiveAllFor1269");
			System.err.println("reportFiveAllFor1269");
			return "reportFiveAllFor1269";
		}
		
		if(extensivePileUsage > 0) {
			System.err.println("reportFiveAllFor1338");
			System.err.println("reportFiveAllFor1338");
			return "reportFiveAllFor1338";
		}
		
		System.err.println("reportFiveAll");
		System.err.println("reportFiveAll");
		return "reportFiveAll";
	}
	
	
	//엑셀 전체 출력 - 사용O
	@RequestMapping(value = "/download/all/excel")
	public String downLoadAllExcel(Model model, @ModelAttribute("domainParam") ReportParam param, BindingResult result, HttpSession session) {
		
		System.err.println("/download/all/excel");
		
		int isBig = 0; 
		int role = (int) session.getAttribute("role");
		//int constructionIdx = (int) session.getAttribute("constructionIdx");
		int extensivePileUsage = 0;
		int constructionIdx = 0;
		boolean isHiddenManager  = (boolean) session.getAttribute("isHiddenManager");
		// settingRequired 현장은 엑셀 뷰의 isHiddenManager 게이트를 통과시켜 권한(ubcYn/longCalYn)대로 표시. 구 현장은 미적용.
		if (Boolean.TRUE.equals(session.getAttribute("settingRequired"))) {
			isHiddenManager = true;
		}
		
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx(param.getConstructionIdx());
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
		
		
		List<ReportOneLine> domainList;
		isBig = mapper.isOriginBigAllReports(param.getConstructionIdx());
		Construction targetCon = constructionMapper.get(param.getConstructionIdx());
		
		List<ExcelSignroom> signRoomList = null;
		String constructionName =  null;
		
		if(role == 0) {
			//슈퍼관리자
			constructionIdx = param.getConstructionIdx();
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
			constructionName = constructionMapper.getFullNameByConstruction(param.getConstructionIdx(),role).getName();
			if(param.getConstructionIdx() == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}else if(role == 1) {
			//일반협력사
			constructionIdx = (int) session.getAttribute("constructionIdx");
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(constructionIdx);
			constructionName = constructionMapper.getFullNameByConstruction(constructionIdx ,role).getName();
			if(constructionIdx == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}else if(role == 2) {
			//시공사
			constructionIdx = param.getConstructionIdx();
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
			constructionName = constructionMapper.getFullNameByConstruction(param.getConstructionIdx() ,role).getName();
			if(param.getConstructionIdx() == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}else if(role == 3) {
			//가맹점
			constructionIdx = param.getConstructionIdx();
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
			constructionName = constructionMapper.getFullNameByConstruction(param.getConstructionIdx() ,role).getName();
			if(param.getConstructionIdx() == 815) {
				constructionName = constructionName.replaceAll("두산에너빌리티 선일산업", "").trim();
			}
		}
		
		System.err.println("constructionName : " + constructionName);
		
		if(isBig > 0) {
			Construction con = constructionMapper.get(constructionIdx);
			if(param.getConstructionIdx() > 0) {
				domainList = extensivePileUsage > 0 ? mapper.getListByParamExtensivePileUsageExcelAllBig(param) : mapper.getListByParamExcelAllBig(param);
			}else {
				domainList = new ArrayList<ReportOneLine>();
			}
			enablePreciseGongSacForTargetDevice(domainList, param.getConstructionIdx());
			addOptionalColumnFlags(model, domainList);
			try {
				if((int) session.getAttribute("role") == 3) {
					model.addAttribute("longCalYn", targetCon.getLongCalYn());
					model.addAttribute("originDataYn", targetCon.getOriginDataYn());
					model.addAttribute("ubcYn", targetCon.getUbcYn());
					model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
				}else {
					model.addAttribute("longCalYn", con.getLongCalYn());
					model.addAttribute("originDataYn", con.getOriginDataYn());
					model.addAttribute("ubcYn", con.getUbcYn());
					model.addAttribute("showPdfYn", con.getShowPdfYn());
				}
			}catch (Exception e) {
				model.addAttribute("longCalYn", 0);
				model.addAttribute("originDataYn", 0);
				model.addAttribute("ubcYn", 0);
				model.addAttribute("showPdfYn", 0);
			}
			
			overrideReportFlagsBySetting(model, session);
			model.addAttribute("role", role);
			model.addAttribute("isHiddenManager", isHiddenManager);
			model.addAttribute("domainList", domainList);
			model.addAttribute("constructionIdx", constructionIdx);
			model.addAttribute("param", param);
			model.addAttribute("signRoomList", signRoomList);
			model.addAttribute("constructionName", constructionName);
			model.addAttribute("extensivePileUsage", extensivePileUsage);
			
			if(constructionIdx == 645) {
				System.err.println("reportTenAllJh");
				System.err.println("reportTenAllJh");
				return "reportTenAllJh";
			}
			

			if(constructionIdx == 1269 || param.getConstructionIdx() == 1269) {
				System.err.println("reportTenAllFor1269");
				System.err.println("reportTenAllFor1269");
				return "reportTenAllFor1269";
			}
			
			
			if(extensivePileUsage > 0) {
				System.err.println("reportTenAllFor1338");
				System.err.println("reportTenAllFor1338");
				return "reportTenAllFor1338";
			}
			
			System.err.println("reportTenAll");
			System.err.println("reportTenAll");
			return "reportTenAll";
		}
		Construction con = constructionMapper.get(constructionIdx);
		if(param.getConstructionIdx() > 0) {
			//domainList = mapper.getListByParamExcelAll(param);
			domainList = extensivePileUsage > 0 ? mapper.getListByParamExtensivePileUsageExcelAll(param) : mapper.getListByParamExcelAll(param);
		}else {
			domainList = new ArrayList<ReportOneLine>();
		}
		enablePreciseGongSacForTargetDevice(domainList, param.getConstructionIdx());
		addOptionalColumnFlags(model, domainList);
		try {
			if((int) session.getAttribute("role") == 3) {
				model.addAttribute("longCalYn", targetCon.getLongCalYn());
				model.addAttribute("originDataYn", targetCon.getOriginDataYn());
				model.addAttribute("ubcYn", targetCon.getUbcYn());
				model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
			}else {
				model.addAttribute("longCalYn", con.getLongCalYn());
				model.addAttribute("originDataYn", con.getOriginDataYn());
				model.addAttribute("ubcYn", con.getUbcYn());
				model.addAttribute("showPdfYn", con.getShowPdfYn());
			}
		}catch (Exception e) {
			model.addAttribute("longCalYn", 0);
			model.addAttribute("originDataYn", 0);
			model.addAttribute("ubcYn", 0);
			model.addAttribute("showPdfYn", 0);
		}
		
		overrideReportFlagsBySetting(model, session);
		model.addAttribute("role", role);
		model.addAttribute("domainList", domainList);
		model.addAttribute("isHiddenManager", isHiddenManager);
		model.addAttribute("constructionIdx", constructionIdx);
		model.addAttribute("param", param);
		model.addAttribute("signRoomList", signRoomList);
		model.addAttribute("constructionName", constructionName);
		model.addAttribute("extensivePileUsage", extensivePileUsage);
		
		if(constructionIdx == 645) {
			System.err.println("reportFiveAllJh");
			System.err.println("reportFiveAllJh");
			return "reportFiveAllJh";
		}
		
		if(constructionIdx == 1082 || param.getConstructionIdx() == 1082) {
			System.err.println("reportFiveAllBy");
			System.err.println("reportFiveAllBy");
			return "reportFiveAllBy";
		}
		
		if(constructionIdx == 1269 || param.getConstructionIdx() == 1269) {
			System.err.println("reportTenAllFor1269");
			System.err.println("reportTenAllFor1269");
			return "reportTenAllFor1269";
		}
		
		if(extensivePileUsage > 0) {
			System.err.println("reportFiveAllFor1338");
			System.err.println("reportFiveAllFor1338");
			return "reportFiveAllFor1338";
		}
		
		
		System.err.println("reportFiveAll");
		System.err.println("reportFiveAll");
		return "reportFiveAll";
	}
	
	//http://localhost:8080/web-template-mybatis/report/origin/download/all/excel?constructionIdx=812
	//사용하지 않는것 같음...
	//일단 중요하지 않는 걸로
	/**@RequestMapping(value = "/origin/download/all/excel")
	public String originDownLoadAllExcel(Model model, @ModelAttribute("domainParam") ReportParam param, BindingResult result, HttpSession session) {
		
		System.err.println("/origin/download/all/excel");
		
		int isBig = 0; 
		int role = (int) session.getAttribute("role");
		int constructionIdx = (int) session.getAttribute("constructionIdx");
		boolean isHiddenManager  = (boolean) session.getAttribute("isHiddenManager");
		// settingRequired 현장은 엑셀 뷰의 isHiddenManager 게이트를 통과시켜 권한(ubcYn/longCalYn)대로 표시. 구 현장은 미적용.
		if (Boolean.TRUE.equals(session.getAttribute("settingRequired"))) {
			isHiddenManager = true;
		}
		
		List<ReportOneLine> domainList;
		isBig = originReportMapper.isBigAllReports(param.getConstructionIdx());
		Construction targetCon = constructionMapper.get(param.getConstructionIdx());
		List<ExcelSignroom> signRoomList = null;
		if(role == 0) {
			//슈퍼관리자
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
		}else if(role == 1) {
			//일반협력사
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(constructionIdx);
		}else if(role == 2) {
			//시공사
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
		}else if(role == 3) {
			//가맹점
			signRoomList = excelSignroomMapper.getFindByConstructionIdxAndOrderBy(param.getConstructionIdx());
		}
		
		if(isBig > 0) {
			Construction con = constructionMapper.get(constructionIdx);
			if(param.getConstructionIdx() > 0) {
				domainList = originReportMapper.getListByParamExcelAllBig(param);
			}else {
				domainList = new ArrayList<ReportOneLine>();
			}
			try {
				if((int) session.getAttribute("role") == 3) {
					model.addAttribute("longCalYn", targetCon.getLongCalYn());
					model.addAttribute("originDataYn", targetCon.getOriginDataYn());
					model.addAttribute("ubcYn", targetCon.getUbcYn());
					model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
				}else {
					model.addAttribute("longCalYn", con.getLongCalYn());
					model.addAttribute("originDataYn", con.getOriginDataYn());
					model.addAttribute("ubcYn", con.getUbcYn());
					model.addAttribute("showPdfYn", con.getShowPdfYn());
				}
			}catch (Exception e) {
				model.addAttribute("longCalYn", 0);
				model.addAttribute("originDataYn", 0);
				model.addAttribute("ubcYn", 0);
				model.addAttribute("showPdfYn", 0);
			}
			
			overrideReportFlagsBySetting(model, session);
			model.addAttribute("role", role);
			model.addAttribute("isHiddenManager", isHiddenManager);
			model.addAttribute("domainList", domainList);
			model.addAttribute("constructionIdx", constructionIdx);
			model.addAttribute("param", param);
			model.addAttribute("signRoomList", signRoomList);
			
			if(constructionIdx == 645) {
				System.err.println("reportTenAllJh");
				System.err.println("reportTenAllJh");
				return "reportTenAllJh";
			}
			System.err.println("reportTenAll");
			System.err.println("reportTenAll");
			return "reportTenAll";
		}
		//작은것들..
		Construction con = constructionMapper.get(constructionIdx);
		if(param.getConstructionIdx() > 0) {
			domainList = originReportMapper.getListByParamExcelAll(param);
		}else {
			domainList = new ArrayList<ReportOneLine>();
		}
		try {
			if((int) session.getAttribute("role") == 3) {
				model.addAttribute("longCalYn", targetCon.getLongCalYn());
				model.addAttribute("originDataYn", targetCon.getOriginDataYn());
				model.addAttribute("ubcYn", targetCon.getUbcYn());
				model.addAttribute("showPdfYn", targetCon.getShowPdfYn());
			}else {
				model.addAttribute("longCalYn", con.getLongCalYn());
				model.addAttribute("originDataYn", con.getOriginDataYn());
				model.addAttribute("ubcYn", con.getUbcYn());
				model.addAttribute("showPdfYn", con.getShowPdfYn());
			}
		}catch (Exception e) {
			model.addAttribute("longCalYn", 0);
			model.addAttribute("originDataYn", 0);
			model.addAttribute("ubcYn", 0);
			model.addAttribute("showPdfYn", 0);
		}
		overrideReportFlagsBySetting(model, session);
		model.addAttribute("role", role);
		model.addAttribute("isHiddenManager", isHiddenManager);
		model.addAttribute("domainList", domainList);
		model.addAttribute("constructionIdx", constructionIdx);
		model.addAttribute("param", param);
		model.addAttribute("signRoomList", signRoomList);

		if(constructionIdx == 645) {
			System.err.println("reportFiveAllJh");
			System.err.println("reportFiveAllJh");
			return "reportFiveAllJh";
		}
		
		System.err.println("reportFiveAll");
		System.err.println("reportFiveAll");
		return "reportFiveAll";
	}
	**/
	
	@ResponseBody
	@Transactional
	@RequestMapping(value = "/doRestoreMulti", method = RequestMethod.POST)
	public boolean doRestoreMulti(@RequestBody List<UpdateReport> report, HttpSession session) {
		try {
			for (UpdateReport updateReport : report) {
				doRestore(updateReport, (String) session.getAttribute("userId"));
			}
		}catch (Exception e) {
			// catch만 하고 예외를 삼키면 @Transactional 경계 밖으로 예외가 나가지 않아
			// 이미 처리된 앞 항목들이 롤백되지 않고 그대로 커밋된다. 명시적으로 rollback-only 표시.
			TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
			return false;
		}
		return true;
	}
	
	
	public void doRestore(UpdateReport report, String userId) {
		// 기존 복구 로직 실행 직전 전체 스냅샷 저장
		reportHistoryService.saveBeforeChange(report.getId(), ReportHistoryService.STATUS_RESTORE, userId);
		mapper.doRestore(report.getId());
	}
	
	@ResponseBody
	@Transactional
	@RequestMapping(value = "/doDeleteMulti", method = RequestMethod.POST)
	public boolean doDeleteMulti(@RequestBody List<UpdateReport> report, HttpSession session) {
		try {
			for (UpdateReport updateReport : report) {

				doDelete(updateReport, (String) session.getAttribute("userId"));
			}
		}catch (Exception e) {
			TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
			return false;
		}
		return true;
	}
	
	public void doDelete(UpdateReport report, String userId) {
		// 기존 삭제 로직 실행 직전 전체 스냅샷 저장
		reportHistoryService.saveBeforeChange(report.getId(), ReportHistoryService.STATUS_DELETE, userId);
		mapper.doDelete(report.getId());
	}
	
	@ResponseBody
	@Transactional
	@RequestMapping(value = "/update/report", method = RequestMethod.POST)
	public boolean updateReport(@RequestBody UpdateReport report, HttpSession session) {
		boolean hasInvalidPenetration = false;
		if (report.getPenetrations() != null) {
			for (Penetration penetration : report.getPenetrations()) {
				if (penetration.hasInvalidValue()) {
					hasInvalidPenetration = true;
					break;
				}
			}
		}
		if (report.hasInvalidDepthInput() || hasInvalidPenetration) {
			return false;
		}
		
		
		/**report.setUltimateBearingCapacity(String.valueOf(calDanish(report)));
		int result = mapper.update(report);
		if(result > 0) {
			//전체를 다 삭제하고.
			pieceMapper.deleteByReportIdx(report.getId());
			for (Piece piese : report.getPiece()) {
				//다시 다 넣는다.
				if(pieceMapper.insert(piese) == 0) {
					return false;
				}
			}
			
			if(report.getPenetrations() != null) {
				for (Penetration penetration : report.getPenetrations()) {
					if(penetrationMapper.get(penetration.getId()) != null) {
						penetrationMapper.update(penetration);
					}else {
						penetrationMapper.insert(penetration);
					}
				}
			}
		}
		return true;**/
		
		
		int constructionIdx = mapper.getConstructionIdx(report.getId());
		System.err.println("constructionIdx : " + constructionIdx);
		
		//ConstructionSetting setting = holder.get();
		int extensivePileUsage = 0;
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx(constructionIdx);
		System.err.println("usage : " + usage);
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
		
		try {
			// 클라이언트가 빈 값을 0으로 보내더라도 DB의 기존 NULL은 유지한다.
			Float originalGongSac = mapper.getRawGongSac(report.getId());
			if (!report.isGongSacProvided()) {
				report.setExistingGongSac(originalGongSac);
			}
			if (originalGongSac == null) {
				report.setPreserveNullGongSac(true);
			}
		report.setVersion(report.getStoredGongSac() == null ? "v2" : "v3");
			// 기존 기록지 수정 로직 실행 직전 전체 스냅샷 저장
			reportHistoryService.saveBeforeChange(report.getId(), ReportHistoryService.STATUS_UPDATE, (String) session.getAttribute("userId"));
		} catch (Exception e) {
			// 이미 삭제된 id 등으로 스냅샷 저장이 실패하는 경우 500 대신 기존처럼 false를 반환
			TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
			return false;
		}
		applyDepthCalculations(report);
		if (Boolean.TRUE.equals(session.getAttribute("isRoleFive"))) {
			preservePenetrationValues(report);
		}
		report.setUltimateBearingCapacity(String.valueOf(calDanish(report)));
		int result = mapper.update(report);
		if (result > 0 && report.isPreserveNullGongSac()) {
			mapper.clearGongSac(report.getId());
		}
		if(result > 0) {
			//전체를 다 삭제하고.
			System.err.println("Piece 전체를 다 삭제하고.");
			pieceMapper.deleteByReportIdx(report.getId());
			List<Piece> clearPieces = Utill.filterPieces(report.getPiece(), extensivePileUsage);
			System.err.println("clearPieces : " + clearPieces.size());
			for (Piece piese : clearPieces) {
				//다시 다 넣는다.
				if(pieceMapper.insert(piese) == 0) {
					return false;
				}
			}
			
			
			if (!Boolean.TRUE.equals(session.getAttribute("isRoleFive")) && report.getPenetrations() != null) {
				for (Penetration penetration : report.getPenetrations()) {
					if(penetrationMapper.get(penetration.getId()) != null) {
						penetrationMapper.update(penetration);
					}else {
						penetrationMapper.insert(penetration);
					}
				}
			}
		}
		return true;
	}
	
	/**@ResponseBody
	@RequestMapping(value = "/update/reportMulti", method = RequestMethod.POST)
	public boolean updateReportMulti(@RequestBody List<UpdateReport> report) {
		try {
			for (UpdateReport updateReport : report) {  
				updateReportOne(updateReport);
			}
		}catch (Exception e) {
			return false;
		}
		return true;
	}*/
	
	
	@Transactional
	@ResponseBody
	@RequestMapping(value = "/update/reportMulti", method = RequestMethod.POST)
	public boolean updateReportMulti(@RequestBody List<UpdateReport> reports, HttpSession session) {
		if (reports == null || reports.isEmpty()) {
			return false;
		}

		for (UpdateReport report : reports) {
			if (!updateReportOne(report, (String) session.getAttribute("userId"), !Boolean.TRUE.equals(session.getAttribute("isRoleFive")))) {
				throw new IllegalStateException("기록지 수정 중 오류가 발생했습니다.");
			}
		}
		return true;
	}
	
	
	@Transactional
	public boolean updateReportOne(UpdateReport report, String userId, boolean canEditPenetration) {
		if (!canEditPenetration) {
			preservePenetrationValues(report);
		}
		
		int extensivePileUsage = 0;
		
		int construnctioIdx = mapper.getConstructionIdx(report.getId());
		
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx(construnctioIdx);
		
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
	    // 기존 기록지 수정 로직 실행 직전 전체 스냅샷 저장
		reportHistoryService.saveBeforeChange(report.getId(), ReportHistoryService.STATUS_UPDATE, userId);
		// V2에서 전송한 기록지의 NULL 공삭공은 수정 요청으로 0/계산값으로 바꾸지 않음
		Float originalGongSac = mapper.getRawGongSac(report.getId());
		if (!report.isGongSacProvided()) {
			report.setExistingGongSac(originalGongSac);
		}
		if (originalGongSac == null) {
			report.setPreserveNullGongSac(true);
		}
		report.setVersion(report.getStoredGongSac() == null ? "v2" : "v3");

	    // 1. 계산값 설정
	    applyDepthCalculations(report);
	    report.setUltimateBearingCapacity(String.valueOf(calDanish(report)));

	    // 2. 메인 report update
	    int result = mapper.update(report);
		if (result > 0 && report.isPreserveNullGongSac()) {
			mapper.clearGongSac(report.getId());
		}
	    if (result <= 0) {
	        System.out.println("Report update 실패: ID = " + report.getId());
	        return false;
	    }

	    // 3. 기존 piece 삭제
	    int deletedCount = pieceMapper.deleteByReportIdx(report.getId());
	    if (deletedCount < 0) {
	        System.out.println("Piece 삭제 실패: report ID = " + report.getId());
	        //throw new RuntimeException("Delete failed for report ID: " + report.getId());
	        return false;
	    }

	    // 4. piece 재삽입
	    //if (report.getPiece() != null) {
	    //    for (Piece piece : report.getPiece()) {
	    //        if (pieceMapper.insert(piece) == 0) {
	    //            throw new RuntimeException("Insert failed for piece in report ID: " + report.getId());
	    //        }
	    //    }
	    //}
	    
	    List<Piece> clearPieces = Utill.filterPieces(report.getPiece(), extensivePileUsage);
		System.err.println("clearPieces : " + clearPieces.size());
		for (Piece piese : clearPieces) {
			//다시 다 넣는다.
			if(pieceMapper.insert(piese) == 0) {
				return false;
			}
		}

	    // 5. penetration 처리
	    if(canEditPenetration && report.getPenetrations() != null) {
			for (Penetration penetration : report.getPenetrations()) {
				if(penetrationMapper.get(penetration.getId()) != null) {
					penetrationMapper.update(penetration);
				}else {
					penetrationMapper.insert(penetration);
				}
			}
		}

	    return true;
	}

	private void preservePenetrationValues(UpdateReport report) {
		Report original = mapper.get(report.getId());
		if (original == null) {
			return;
		}
		report.setIntrusionDepth(original.getIntrusionDepth());
		report.setAvgPenetrationValue(original.getAvgPenetrationValue());
		report.setTotalPenetrationValue(original.getTotalPenetrationValue());
	}
	
	/**@Transactional
	public boolean updateReportOne(UpdateReport report) {
	
		report.setUltimateBearingCapacity(String.valueOf(calDanish(report)));
		int result = mapper.update(report);	
		if(result > 0) {
			//전체를 다 삭제하고.
			pieceMapper.deleteByReportIdx(report.getId());
			for (Piece piese : report.getPiece()) {
				//다시 다 넣는다.
				if(pieceMapper.insert(piese) == 0) {
					return false;
				}
			}
			
			if(report.getPenetrations() != null) {
				for (Penetration penetration : report.getPenetrations()) {
					if(penetrationMapper.get(penetration.getId()) != null) {
						penetrationMapper.update(penetration);
					}else {
						penetrationMapper.insert(penetration);
					}
				}
			}
		}
		return true;
	}**/
	
	
	@ResponseBody
	@RequestMapping(value = "/test/report", method = RequestMethod.GET)
	public List<Report> test( @ModelAttribute("domainParam") ReportParam param){
		Pagination page;
		
		int totalCount = mapper.getCountByParam(param);
		
		if (param.getPageSize() > 0 && param.getPageGroupSize() > 0) {
			page = new Pagination(param.getPageSize(), param.getPageGroupSize(), totalCount, param.getCurrentPage());
		} else {
			page = new Pagination(totalCount, param.getCurrentPage());
		}
		
		List<Report> domainList = mapper.getListByParam(page.getStartRow(), page.getPageSize(), param);
		for (Report d : domainList) {
			d.setPiece(pieceMapper.getListByReportIdx(d.getId()));
			d.setPenetrations(penetrationMapper.getListByReportIdx(d.getId()));
		}
		return domainList;
	}
	
	@ResponseBody
	@Transactional
	@RequestMapping(value = "/doRestore", method = RequestMethod.POST)
	public boolean doRestore(@RequestParam("id") int id, HttpSession session) {
		try {
			// 기존 복구 로직 실행 직전 전체 스냅샷 저장
			reportHistoryService.saveBeforeChange(id,  ReportHistoryService.STATUS_RESTORE, (String) session.getAttribute("userId"));
			return mapper.doRestore(id) > 0;
		} catch (Exception e) {
			// 이미 삭제/변경되어 존재하지 않는 id 등으로 스냅샷 저장이 실패하는 경우
			// 기존처럼(예외 없이) false를 반환해 프론트의 성공/실패 처리와 호환되게 한다.
			TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
			return false;
		}
	}

	@ResponseBody
	@Transactional
	@RequestMapping(value = "/doDelete", method = RequestMethod.POST)
	public boolean doDelete(@RequestParam("id") int id, HttpSession session) {
		try {
			//pieceMapper.delete(id)
			// 기존 삭제 로직 실행 직전 전체 스냅샷 저장
			reportHistoryService.saveBeforeChange(id, ReportHistoryService.STATUS_DELETE, (String) session.getAttribute("userId"));
			return mapper.doDelete(id) > 0;
		} catch (Exception e) {
			TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
			return false;
		}
	}
	
//	private double calDanish(float S){
//
//        if(S < 0){
//            S = Math.abs(S);
//        }
//
//        float EH = Float.parseFloat(Utill.stringNullCheck(binding.hammaEfficiency.getText().toString()) ? binding.hammaEfficiency.getText().toString() : "0");
//        float WR = Float.parseFloat(Utill.stringNullCheck(binding.hammaT.getText().toString()) ? binding.hammaT.getText().toString() : "0");
//        float H =  Float.parseFloat(Utill.stringNullCheck(binding.fallMeter.getText().toString()) ? binding.fallMeter.getText().toString() : "0");
//        float L =  Float.parseFloat(Utill.stringNullCheck(binding.totalConnectWidth.getText().toString()) ? binding.totalConnectWidth.getText().toString() : "0");
//        float A =  Float.parseFloat(Utill.stringNullCheck(binding.crossSection.getText().toString()) ? binding.crossSection.getText().toString() : "0");
//        float E =  Float.parseFloat(Utill.stringNullCheck(binding.modulusElasticity.getText().toString()) ? binding.modulusElasticity.getText().toString() : "0");
//
//        double RU = MathUtill.calDanish(EH, WR, (H * 100), (L * 100) ,A , E, (S / 10));
//        if(Double.isInfinite(RU)){
//            return 0;
//        }else if(Double.isNaN(RU)){
//            return  0;
//        }else{
//            return RU;
//        }
//    }
	
	private int calDanish(UpdateReport report){

        float EH = Float.parseFloat(Utill.stringNullCheck(report.getHammaEfficiency()) ? report.getHammaEfficiency() : "0");
        float WR = Float.parseFloat(Utill.stringNullCheck(report.getHammaT()) ? report.getHammaT() : "0");
        float H =  Float.parseFloat(Utill.stringNullCheck(report.getFallMeter()) ? report.getFallMeter() : "0");
        float L =  Float.parseFloat(Utill.stringNullCheck(report.getIntrusionDepth()) ? report.getIntrusionDepth() : "0");
        float A =  Float.parseFloat(Utill.stringNullCheck(report.getCrossSection()) ? report.getCrossSection() : "0");
        float E =  Float.parseFloat(Utill.stringNullCheck(report.getModulusElasticity()) ? report.getModulusElasticity() : "0");
        float S =  Float.parseFloat(Utill.stringNullCheck(report.getAvgPenetrationValue()) ? report.getAvgPenetrationValue() : "0");
        
        double RU = MathUtil.calDanish(EH, WR, ( H * 100), (L * 100) ,A , E, (S / 10));
        if(Double.isInfinite(RU)){
            return 0;
        }else if(Double.isNaN(RU)){
            return  0;
        }else{
            //return (int) RU;
            return (int) Double.parseDouble(String.format("%.0f",(RU * 9.8)));
        }
    }  
	
	
	@RequestMapping(value = "/regist", method = RequestMethod.GET)
	public void regist(Model model) throws InstantiationException, IllegalAccessException {
		model.addAttribute("domain", new Report());
	}

	@RequestMapping(value = "/regist", method = RequestMethod.POST)
	public String regist(@ModelAttribute("domain") Report domain, SessionStatus sessionStatus) {
		System.err.println("domain : {} " +  domain);
		if (mapper.insert(domain) == 1) {
			return "/report/regist";
		}
		return "/report/regist";
	}
	
	@ResponseBody
	@RequestMapping(value = "/today/list", method = RequestMethod.POST)
	public List<ReportOneLine> getTodayList(@RequestParam("constructionIdx") int constructionIdx , @RequestParam("machineNumber") String machineNumber , @RequestParam("currentDateTime") String currentDateTime){
		
		System.err.println("constructionIdx : " + constructionIdx);
		int extensivePileUsage = 0;
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx(constructionIdx);
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
		System.err.println("extensivePileUsage : " + extensivePileUsage);
		return extensivePileUsage > 0 ? mapper.getTodayListByPdfExtensivePileUsage(constructionIdx, machineNumber, currentDateTime) : mapper.getTodayListByPdf(constructionIdx, machineNumber, currentDateTime);
	}
	
	@ResponseBody
	@RequestMapping(value = "/machine/list", method = RequestMethod.POST)
	public List<ReportOneLine> getTodayList(@RequestParam("constructionIdx") int constructionIdx , @RequestParam("machineNumber") String machineNumber){
		int extensivePileUsage = 0;
		ExtensivePileUsage usage = extensivePileUsageMapper.findByConstructionIdx(constructionIdx);
		if(usage != null) {
			extensivePileUsage = usage.getIsUsed();
		}else {
			extensivePileUsage = 0;
		}
		return extensivePileUsage > 0 ? mapper.getMachineListByPdfExtensivePileUsage(constructionIdx, machineNumber) : mapper.getMachineListByPdf(constructionIdx, machineNumber);
	}
	
	@ModelAttribute
	public void setSessionInfo(Model model, HttpSession session) {
		SessionInfo sessionInfo = new SessionInfo();
		sessionInfo.setUserId((String) session.getAttribute("userId"));
		sessionInfo.setUserName((String) session.getAttribute("userName"));
		sessionInfo.setRole((Integer) session.getAttribute("role"));
		sessionInfo.setConstructionIdx((Integer) session.getAttribute("constructionIdx"));
		sessionInfo.setHiddenManager((Boolean) session.getAttribute("isHiddenManager"));
		sessionInfo.setGroupIdx((Integer) session.getAttribute("groupIdx"));	
		sessionInfo.setFcIdx((Integer) session.getAttribute("fcIdx"));	
		sessionInfo.setShowPdfYn((Boolean) session.getAttribute("showPdfYn"));	
	    model.addAttribute("sessionInfo", sessionInfo);
	}
	
	/* SuperAdmin 혹은 권한 있는 사용자가 새로운 기록을 등록/복사 */
	
	@Transactional
	@ResponseBody
	@RequestMapping(value = {"/insertCopied", "/insertNew"}, method = RequestMethod.POST)
	public boolean insertReport(@RequestBody UpdateReport newReport, HttpSession session) {
	    Integer role = (Integer) session.getAttribute("role");
	    if (role == null || role != 0) {
	        return false;
	    }
	    
	    try {
	        // 복사 원본이 NULL이면 새 기록지에도 NULL을 그대로 저장
	        Float sourceGongSac = newReport.getSourceReportId() > 0
	                ? mapper.getRawGongSac(newReport.getSourceReportId())
	                : (!newReport.isGongSacProvided() || newReport.isGongSacNull()
	                        ? null : newReport.getGongSac());
	        if (newReport.getSourceReportId() > 0 && !newReport.isGongSacProvided()) {
	            newReport.setExistingGongSac(sourceGongSac);
	        }
	        if (sourceGongSac == null) {
	            newReport.setPreserveNullGongSac(true);
	        }
	        newReport.setVersion(newReport.getStoredGongSac() == null ? "v2" : "v3");
	        mapper.insertCopiedReport(newReport);
	        int newReportId = newReport.getId(); 
	        if (newReport.isPreserveNullGongSac()) {
	            mapper.clearGongSac(newReportId);
	        }

	        if (newReport.getPiece() != null) {
	            for (Piece piece : newReport.getPiece()) {
	                piece.setReportIdx(newReportId);
	                mapper.insertPiece(piece);
	            }
	        }
	        if (newReport.getPenetrations() != null) {
	            for (Penetration pntr : newReport.getPenetrations()) {
	                pntr.setReportIdx(newReportId);  
	                mapper.insertPenetration(pntr);
	            }
	        }
	        return true; 
	    } catch (Exception e) {
	        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
	        e.printStackTrace();
	        return false;
	    }
	}

	private void applyDepthCalculations(UpdateReport report) {
	    String enteredDepth = report.getIntrusionDepth();
	    BigDecimal drilling = report.getDrillingDepth() == null || report.getDrillingDepth().trim().isEmpty()
	            ? BigDecimal.ZERO : new BigDecimal(report.getDrillingDepth().trim());
	    BigDecimal gongSac = new BigDecimal(Float.toString(report.getGongSac()));
	    BigDecimal intrusionDepth = enteredDepth == null || enteredDepth.trim().isEmpty()
	            ? drilling.subtract(gongSac)
	            : new BigDecimal(enteredDepth.trim());
	    report.setIntrusionDepth(intrusionDepth.stripTrailingZeros().toPlainString());
	    Device device = deviceMapper.get(report.getDeviceIdx());
	    int constructionIdx = report.getId() > 0 ? mapper.getConstructionIdx(report.getId())
	            : (device == null ? 0 : device.getConstructionIdx());
	    report.setBalance(displayedBalance(constructionIdx, report.getTotalConnectWidth(),
	            intrusionDepth.toPlainString(), drilling.toPlainString()).floatValue());
	}

	private BigDecimal displayedBalance(int constructionIdx, String total, String intrusion, String drilling) {
	    BigDecimal result;
	    if (constructionIdx == 944 || constructionIdx == 1136) {
	        result = legacyBalance(total, intrusion, drilling);
	        return result.max(BigDecimal.ZERO);
	    }
	    try {
	        result = decimal(total).subtract(decimal(intrusion));
	        return result.setScale(2, RoundingMode.HALF_UP).max(BigDecimal.ZERO);
	    } catch (NumberFormatException e) {
	        return BigDecimal.ZERO;
	    }
	}

	private BigDecimal legacyBalance(String total, String intrusion, String drilling) {
	    try {
	        return decimal(total).subtract(decimal(intrusion)).subtract(decimal(drilling))
	                .setScale(2, RoundingMode.HALF_UP);
	    } catch (NumberFormatException e) {
	        return BigDecimal.ZERO;
	    }
	}

	private BigDecimal decimal(String value) {
	    return value == null || value.trim().isEmpty() ? BigDecimal.ZERO : new BigDecimal(value.trim());
	}
	
	@ResponseBody
	@Transactional
	@RequestMapping(value = "/update/date", method = RequestMethod.POST)
	public boolean updateReportDate(@RequestBody UpdateReport report, HttpSession session) {
	    Integer role = (Integer) session.getAttribute("role");
	    if (role == null || role != 0) return false;

	    try {
			// 기존 시공일 수정 로직 실행 직전 전체 스냅샷 저장
	    	reportHistoryService.saveBeforeChange(report.getId(), ReportHistoryService.STATUS_UPDATE, (String) session.getAttribute("userId"));
	        return mapper.updateDateOnly(report) > 0;
	    } catch (Exception e) {
	        e.printStackTrace();
	        return false;
	    }
	}
	
	@ResponseBody
	@Transactional
	@RequestMapping(value = "/update/changeDeviceMulti", method = RequestMethod.POST)
	public boolean changeDeviceMulti(@RequestBody List<Report> reportList, HttpSession session) {
		Integer role = (Integer) session.getAttribute("role");
		if (role == null || role != 0) return false;

		int successCount = 0;
		for (Report report : reportList) {
			// 기존 호기 변경 로직 실행 직전 전체 스냅샷 저장
			reportHistoryService.saveBeforeChange(report.getId(), ReportHistoryService.STATUS_UPDATE, (String) session.getAttribute("userId"));
			successCount += mapper.updateChangeDevice(report);
		}
		return successCount == reportList.size();
	}
	
	@ModelAttribute
	public void setBreadcrumbData(@RequestParam(value = "id", required = false, defaultValue = "0") int id, Model model) {
	    if(id > 0) {
	    	Report breadcrumb = mapper.getBreadcrumbInfo(id);
	        if(breadcrumb != null) {
	            model.addAttribute("breadcrumb", breadcrumb);
	        }
	    }
	}
}
