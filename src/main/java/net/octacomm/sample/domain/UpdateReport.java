package net.octacomm.sample.domain;

import java.util.List;

import lombok.Data;

@Data
public class UpdateReport implements Domain {
	
	private int id;
	
	private int deviceIdx;
	//파일종류 2020-05-13 new
	private String pileType;
	// 항타기 종류
	private String machineType;
	//공법 2020-05-13 new
	private String method;
	//파일규격
	private String pileStandard;
	//위치
	private String location;
	//헤머무게
	private String hammaT;
	//낙하높이
	private String fallMeter;
	//관리기준
	private String managedStandard;
	
	private String ultimateBearingCapacity;
	//잔량
	private float balance;
	//파일넘버
	private String pileNo;
	//천공깊이
	private String drillingDepth;
	private boolean invalidDepthInput;
	//천공깊이
	private String directDrillingDepth;
	//전석층천공
	private String stDrillingDepth;
	//토사천공
	private String sdDrillingDepth;
	//관잎깊이
	private String intrusionDepth;
	//조각
	private List<Piece> piece;
	
	private List<Penetration> penetrations;
	//용접개소
	private String connectLength;
	//합계
	private String totalConnectWidth;
	//평균관입량
	private String avgPenetrationValue;
	
	private String totalPenetrationValue;
	
	private String createDate;
	
	private String currentDateTime;
	
	private float gongSac;
	/* JSON 원문에 gongSac 키가 포함되었는지 여부 */
	private boolean gongSacProvided;

	/* 복사 작업에 사용된 원본 기록지 */
	private int sourceReportId;

	/* DB 원본 gongSac이 NULL인 레거시 기록인지 여부 */
	private boolean preserveNullGongSac;

	/* JSON 원문에서 gongSac 입력값이 비어 있었는지 여부 */
	private boolean gongSacNull = false;

	private String version;
   //단면적
    private String crossSection;
    //함마 효율
    private String hammaEfficiency;
    //탄성 계수
    private String modulusElasticity;

    private String machineNumber;
    
    private String bigo;
    
    private String sprCol1;
	// 상부RPM (기존 sprCol1과 별도 저장)
	private String topRpm;
    
    private int isDuple;
	
	public float getGongSac() {
		return gongSac;
	}
	public void setGongSac(Float gongSac) {
		this.gongSacProvided = true;
		this.gongSacNull = gongSac == null;
		this.gongSac = gongSac == null ? 0.0f : gongSac;
	}

	public boolean isGongSacProvided() {
		return gongSacProvided;
	}

	/* 요청에 gongSac이 없을 때 */
	public void setExistingGongSac(Float gongSac) {
		this.gongSacNull = gongSac == null;
		this.gongSac = gongSac == null ? 0.0f : gongSac;
	}

	public int getSourceReportId() {
		return sourceReportId;
	}

	public void setSourceReportId(int sourceReportId) {
		this.sourceReportId = sourceReportId;
	}

	public boolean isPreserveNullGongSac() {
		return preserveNullGongSac;
	}

	public void setPreserveNullGongSac(boolean preserveNullGongSac) {
		this.preserveNullGongSac = preserveNullGongSac;
	}

	public boolean isGongSacNull() {
		return gongSacNull;
	}

	public void setGongSacNull(boolean gongSacNull) {
		this.gongSacNull = gongSacNull;
	}

	public String getVersion() {
		return version;
	}

	public void setVersion(String version) {
		this.version = version;
	}

	//잔량
	public float getBalance() {
		return balance;
	}
	//잔량
	public void setBalance(float balance) {
		this.balance = balance;
	}
	//이음계소
	public String getConnectLength() {
		int length = -1;
		for (Piece list : piece) {
			if(list.getValue() != "" && !list.getValue().equals("0")) {
				if(list.getName() != null) {
					length++;
				}
			}
		}
		return String.valueOf(length == -1 ? 0 : length);
	}
	//이음계소
	public void setConnectLength(String connectLength) {  
		this.connectLength = connectLength;
	}
	//합계  
	public String getTotalConnectWidth() {
		float width = 0;
		for (Piece list : piece) {
			width += Float.parseFloat(list.getValue() != "" ? list.getValue() : "0");
		}
		return String.valueOf(width);
	}
	//합계
	public void setTotalConnectWidth(String totalConnectWidth) {
		this.totalConnectWidth = totalConnectWidth;
	}
	//평균관입량
	public String getAvgPenetrationValue() {
		float width = 0;
		if(penetrations != null) {
			if(penetrations.size() > 0) {
				try {
					for (Penetration penetration : penetrations) {
						String value = penetration.getValue();
						if(value == null || value.trim().isEmpty() || Float.parseFloat(value) == 0) {
							continue;
						}
						width += Float.parseFloat(value);
					}
					int enteredCount = 0;
					for (Penetration penetration : penetrations) {
						String value = penetration.getValue();
						if(value != null && !value.trim().isEmpty() && Float.parseFloat(value) != 0) {
							enteredCount++;
						}
					}
					if(enteredCount == 0) {
						return "0";
					}
					System.err.println("평균관입량 :  " + String.valueOf(width / enteredCount));
					return String.valueOf(String.format("%.1f" , width / enteredCount));
				}catch (NullPointerException e) {
					return avgPenetrationValue;
				}catch (NumberFormatException e) {
					return avgPenetrationValue;
				}
			}
			return "0";
			
		}
		return avgPenetrationValue;
	
	}
	public void setAvgPenetrationValue(String avgPenetrationValue) {
		this.avgPenetrationValue = avgPenetrationValue;
	}
	
	//최종관입량
	public String getTotalPenetrationValue() {
		
		if(penetrations != null) {
			
			if(penetrations.size() > 0) {
				
				float width = 0;
				try {
					for (Penetration penetration : penetrations) {
						String value = penetration.getValue();
						if(value != null && !value.trim().isEmpty()) {
							width += Float.parseFloat(value);
						}
					}
					System.err.println("최종관입량 :" + String.valueOf(width));
					return String.valueOf(String.format("%.1f" , width));
				}catch (NullPointerException e) {
					return totalPenetrationValue;
				}catch (NumberFormatException e) {
					return totalPenetrationValue;
				}
			}
			return "0";
			
		}
		System.err.println("2");
		return totalPenetrationValue;
		
	}
	
	public void setTotalPenetrationValue(String totalPenetrationValue) {
		this.totalPenetrationValue = totalPenetrationValue;
	}
	
	
	public String getDrillingDepth() {
		return drillingDepth;
	}
	public void setDrillingDepth(String drillingDepth) {
		if (drillingDepth == null) {
			invalidDepthInput = false;
			this.drillingDepth = "0";
			return;
		}
		String normalized = normalizeDepth(drillingDepth);
		boolean valid = normalized != null && isValidDecimal(normalized);
		invalidDepthInput = !valid;
		this.drillingDepth = valid ? normalized : "0";
	}
	
	public String getHammaT() {
		return hammaT;
	}
	public void setHammaT(String hammaT) {
		try {
			Float.parseFloat(hammaT);
			this.hammaT = hammaT;
		}catch (NullPointerException e) {
			e.printStackTrace();
		}
	}
	public String getFallMeter() {
		return fallMeter;
	}
	public void setFallMeter(String fallMeter) {
		try {
			Float.parseFloat(fallMeter);
			this.fallMeter = fallMeter;
		}catch (NullPointerException e) {
			e.printStackTrace();
		}
	}
	public String getManagedStandard() {
		return managedStandard;
	}
	public void setManagedStandard(String managedStandard) {
		try {
			Float.parseFloat(managedStandard);
			this.managedStandard = managedStandard;
		}catch (NullPointerException e) {
			e.printStackTrace();
		}
	}
	public String getIntrusionDepth() {
		return intrusionDepth;
	}

	public void setIntrusionDepth(String intrusionDepth) {
		if (intrusionDepth == null) {
            this.intrusionDepth = "0";
            return;
        }
        String normalized = normalizeDepth(intrusionDepth);
        boolean valid = normalized != null && isValidDecimal(normalized);
        invalidDepthInput = invalidDepthInput || !valid;
        this.intrusionDepth = valid ? normalized : null;
    }

    private String normalizeDepth(String raw) {
        StringBuilder sb = new StringBuilder();
        boolean hasDot = false;
        boolean hasFractionDigit = false;

        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') {
                // 소수점 첫째 자리 이후 숫자는 무시 (예: 1.11 -> 1.1)
                if (hasDot && hasFractionDigit) {
                    continue;
                }
                sb.append(c);
                if (hasDot) {
                    hasFractionDigit = true;
                }
            } else if (c == '.' && !hasDot) {
                // 첫 번째 소수점만 허용, 이후 소수점은 무시 (예: 1.1.1 -> 1.1, 1..2 -> 1.2)
                hasDot = true;
                sb.append(c);
            }
            // 앞/뒤/중간 공백(탭, 줄바꿈, 전각 공백 포함), 문자, 기호는 모두 무시
        }

        String result = sb.toString();
        if (result.isEmpty() || ".".equals(result)) {
            return null;
        }
        if (result.startsWith(".")) {
            result = "0" + result;
        }
        if (result.endsWith(".")) {
            result = result + "0";
        }
        return result;
    }

	public boolean hasInvalidDepthInput() {
		return invalidDepthInput;
	}

	private boolean isValidDecimal(String value) {
		return value == null || value.isEmpty() || value.trim().matches("\\d+(\\.\\d+)?");
	}
    // 계산 표시값이나 레거시 NULL을 0으로 바꾸어 저장하지 않는다.
    @org.codehaus.jackson.annotate.JsonIgnore
    public Float getStoredGongSac() {
        return gongSacNull || preserveNullGongSac ? null : Float.valueOf(gongSac);
    }
}
