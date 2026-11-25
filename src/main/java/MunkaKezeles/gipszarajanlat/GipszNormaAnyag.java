package MunkaKezeles.gipszarajanlat;

/** Normához kötött anyag. A 0 hulladék a norma hulladékát jelenti. */
public class GipszNormaAnyag {

    public int id;
    public int normaId;
    public String nev = "";
    public String egyseg = "";
    public double mennyisegPerEgyseg;
    /** 0 hulladék: a számítás a norma hulladékát használja. */
    public double hulladek;
    public double egysegar;
}
