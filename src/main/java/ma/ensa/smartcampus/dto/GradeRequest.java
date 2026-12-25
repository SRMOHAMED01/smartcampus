package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GradeRequest {
    private Integer course;
    private Integer student;
    private Object cc;
    private Object tp;
    private Object exam;
    private Object result;
    private String sessionType;

    public Integer course() { return course; }
    public Integer student() { return student; }
    public Object cc() { return cc; }
    public Object tp() { return tp; }
    public Object exam() { return exam; }
    public Object result() { return result; }
    public String sessionType() { return sessionType; }
}
