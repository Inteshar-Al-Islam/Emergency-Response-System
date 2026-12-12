package com.emergency.model.entity;

import com.emergency.model.enums.OperationalZone;
import com.emergency.model.enums.RoadNodeType;

/**
 * Road network graph vertex mapped to operational zones and optional receiving hospitals.
 */
public class RoadNode {
    private long nodeId;
    private String nodeCode;
    private String nodeName;
    private OperationalZone operationalZone;
    private RoadNodeType nodeType;
    private Long hospitalId;
    private String hospitalName;

    public long getNodeId() {
        return nodeId;
    }

    public void setNodeId(long nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public OperationalZone getOperationalZone() {
        return operationalZone;
    }

    public void setOperationalZone(OperationalZone operationalZone) {
        this.operationalZone = operationalZone;
    }

    public RoadNodeType getNodeType() {
        return nodeType;
    }

    public void setNodeType(RoadNodeType nodeType) {
        this.nodeType = nodeType;
    }

    public Long getHospitalId() {
        return hospitalId;
    }

    public void setHospitalId(Long hospitalId) {
        this.hospitalId = hospitalId;
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    @Override
    public String toString() {
        return nodeName + " (" + nodeCode + ")";
    }
}
