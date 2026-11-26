package com.boreumdal.model;

/** 읍면동 한 곳. 좌표는 SGIS UTM-K(EPSG:5179, 미터). */
public class Region {

    private String regionCode;   // SGIS 코드 8자리
    private String sido;
    private String sigungu;
    private String dong;
    private double xCoor;
    private double yCoor;
    private int population;      // region_population 에서 합쳐 읽을 때 사용

    public String getRegionCode() { return regionCode; }
    public void setRegionCode(String regionCode) { this.regionCode = regionCode; }
    public String getSido() { return sido; }
    public void setSido(String sido) { this.sido = sido; }
    public String getSigungu() { return sigungu; }
    public void setSigungu(String sigungu) { this.sigungu = sigungu; }
    public String getDong() { return dong; }
    public void setDong(String dong) { this.dong = dong; }
    public double getXCoor() { return xCoor; }
    public void setXCoor(double xCoor) { this.xCoor = xCoor; }
    public double getYCoor() { return yCoor; }
    public void setYCoor(double yCoor) { this.yCoor = yCoor; }
    public int getPopulation() { return population; }
    public void setPopulation(int population) { this.population = population; }

    public String getFullName() { return sido + " " + sigungu + " " + dong; }

    /** 다른 동 중심까지 직선거리(미터). */
    public double distanceTo(Region other) {
        return Math.hypot(xCoor - other.xCoor, yCoor - other.yCoor);
    }
}
