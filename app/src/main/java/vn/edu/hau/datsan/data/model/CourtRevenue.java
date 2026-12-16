package vn.edu.hau.datsan.data.model;

/** Doanh thu của một sân trong một kỳ (để xếp hạng). */
public class CourtRevenue {
    public final long courtId;
    public final String courtName;
    public final boolean deleted;
    public final long revenue;

    public CourtRevenue(long courtId, String courtName, boolean deleted, long revenue) {
        this.courtId = courtId;
        this.courtName = courtName;
        this.deleted = deleted;
        this.revenue = revenue;
    }
}
