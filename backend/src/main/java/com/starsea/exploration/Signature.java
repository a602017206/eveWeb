package com.starsea.exploration;

/**
 * 隐藏信号。跃迁坐标仅在扫描进度满后对扫描者开放。
 */
public record Signature(
        String signatureId,
        String systemId,
        SignatureType type,
        double warpX,
        double warpY
) {
    public double warpZ() {
        return 0.0;
    }

    public String warpCoordinateString() {
        return warpX() + "," + warpY() + "," + warpZ();
    }
}
