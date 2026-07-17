package util;

import java.util.ArrayList;

public class Item {
    public String id;           //識別ID
    public double a;            //識別力パラメータ
    public double b;            //困難度パラメータ
    public double c;            //当て推量パラメータ
    public String field;        //項目領域
    public String field_num;    //項目領域
    public String field2_num;

    public double cnt;
    public String model;        //IRT Model
    public ArrayList<Double> threshold; //GPC 閾値

    //2PLの定数定義
    final double D = 1.701;

    public Item(double paramA, double paramB) {
        this.id = "";
        this.a = paramA;
        this.b = paramB;
        this.c = 0.0;
        this.field = "";
        this.field_num = "";
        this.field2_num = "";
        this.model = "2PL";
        this.threshold = new ArrayList<>();
    }

    public Item() {
        this.id = "";
        this.a = 0.0;
        this.b = 0.0;
        this.c = 0.0;
        this.field = "";
        this.cnt = 0;
        this.model = "2PL";
        this.field_num = "";
        this.field2_num = "";
        this.threshold = new ArrayList<>();
    }

    //項目正答率ICC
    public double ICC(double theta) {
        double r = 0;
        r = c + (1 - c) / (1 + Math.exp(-a * (theta - b)));
        return r;
    }

    public double GPC_Info(double theta) {
        ArrayList<Double> prob = this.GPC_Prob(theta);
        Double f_term = 0.0;
        Double s_term = 0.0;
        for (int k = 0; k < prob.size(); k++) {
            f_term += k * k * prob.get(k);
            s_term += k * prob.get(k);
        }
        f_term = this.a * this.a * f_term;
        s_term = this.a * this.a * s_term * s_term;
        return f_term - s_term;
    }

    /* IRT PRO GPCM */
    public double GPCM_Info(double theta) {
        ArrayList<Double> prob = this.GPCM_Prob(theta);
        Double f_term = 0.0;
        Double s_term = 0.0;
        for (int k = 0; k < prob.size(); k++) {
            f_term += k * k * prob.get(k);
            s_term += k * prob.get(k);
        }
        f_term = this.a * this.a * f_term;
        s_term = this.a * this.a * s_term * s_term;
        return f_term - s_term;
    }

    public ArrayList<Double> GPC_Prob(double theta) {
        int cate_cnt = this.threshold.size();

        ArrayList<Double> prob = new ArrayList<>();
        ArrayList<Double> numerators = new ArrayList<>();
        Double denominator = 0.0;
        Double sum_th_b = 0.0;
        for (int m = 0; m <= cate_cnt; m++) {
            double numerator = 0.0;
            if (m == 0) {
                sum_th_b += theta - 0;
            } else {
                sum_th_b += theta - this.threshold.get(m-1);
            }
            numerator = Math.exp(this.a * sum_th_b);
            denominator += numerator;
            numerators.add(numerator);
        }
        for (Double numerator : numerators) {
            prob.add(numerator / denominator);
        }

        return prob;
    }

    // GPCM-M: b = threshold として Rコードと同じ計算　宮澤先生のやつ
    public ArrayList<Double> GPCM_M_Prob(double theta) {
        ArrayList<Double> cumu = new ArrayList<>();

        // cumu <- c(0, ...)
        cumu.add(0.0);

        double sum = 0.0;
        for (int i = 0; i < this.threshold.size(); i++) {
            sum += this.a * (theta - this.threshold.get(i));
            cumu.add(sum);
        }

        // 数値安定化: exp(cumu - max(cumu))
        double max = Double.NEGATIVE_INFINITY;
        for (double v : cumu) {
            if (v > max) max = v;
        }

        ArrayList<Double> expValues = new ArrayList<>();
        double denominator = 0.0;

        for (double v : cumu) {
            double ev = Math.exp(v - max);
            expValues.add(ev);
            denominator += ev;
        }

        ArrayList<Double> prob = new ArrayList<>();
        for (double ev : expValues) {
            prob.add(ev / denominator);
        }

        return prob;
    }

    public double GPCM_M_Info(double theta) {
        ArrayList<Double> prob = this.GPCM_M_Prob(theta);

        double f_term = 0.0;
        double s_term = 0.0;

        for (int k = 0; k < prob.size(); k++) {
            f_term += k * k * prob.get(k);
            s_term += k * prob.get(k);
        }

        return this.a * this.a * (f_term - s_term * s_term);
    }

    // IRTPROの値をそのまま取得した場合(GPCMのd2, d3, ...の符号を反転させる)
    public ArrayList<Double> GPCM_Prob(double theta) {
        // threshold = {b, d2, d3, ...}
        // bは符号維持(-)、d2以降は符号反転(+) として計算
        int cate_cnt = this.threshold.size();

        ArrayList<Double> prob = new ArrayList<>();
        ArrayList<Double> numerators = new ArrayList<>();
        Double denominator = 0.0;
        Double sum_th_b = 0.0;

        for (int m = 0; m <= cate_cnt; m++) {
            double numerator = 0.0;

            if (m == 0) {
                sum_th_b += theta - 0;
            } else {
                // m-1 が thresholdリストのインデックスになります
                if (m - 1 == 0) {
                    // インデックス0 (b) の場合: 符号は変えない (theta - b)
                    sum_th_b += theta - this.threshold.get(0);
                } else {
                    // インデックス1以降 (d2, d3...) の場合: 符号を反転 (theta - (-d) = theta + d)
                    sum_th_b += theta + this.threshold.get(m - 1);
                }
            }

            numerator = Math.exp(this.a * sum_th_b);
            denominator += numerator;
            numerators.add(numerator);
        }

        for (Double numerator : numerators) {
            prob.add(numerator / denominator);
        }

        return prob;
    }

    //項目情報量関数
    public double getInfo(double theta) {
        double r = 0;
        if (this.model.equals("3PL")) {
            r = (a * a * (1 - ICC(theta)) * (ICC(theta) - c) * (ICC(theta) - c)) / ((1 - c) * (1 - c) * ICC(theta));
            //r = a * a * (1 - ICC(theta)) * ICC(theta);
        } else if (this.model == "GPC") {
            r = this.GPC_Info(theta);
            /*
            ArrayList<Double> prob = this.GPC_Prob(theta);
            Double f_term = 0.0;
            Double s_term = 0.0;
            for (int k = 0; k < prob.size(); k++) {
                f_term += k * k * prob.get(k);
                s_term += k * prob.get(k);
            }
            f_term = this.a * this.a * f_term;
            s_term = this.a * this.a * s_term * s_term;
            r = f_term - s_term;
            */
        } else if (this.model == "GPCM") {
            r = this.GPCM_Info(theta);
            if (r<0){
                System.out.println("this GPC_info is wrong " + (theta));
            }
        } else if (this.model.equals("GPCM-M")) {
            r = this.GPCM_M_Info(theta);
            if (r < 0) {
                System.out.println("this GPCM-M_info is wrong " + theta);
            }
        } else {
            r = this.getInfo_2pl(theta);
        }

        return r;
    }

    //項目正答率ICC
    public double ICC_2pl(double theta) {
        double r = 0;
        r = 1 / (1 + Math.exp(-D * a * (theta - b)));
        return r;
    }


    //項目情報量関数
    public double getInfo_2pl(double theta) {
        double r = 0;
        r = D * D * a * a *  (1 - ICC_2pl(theta)) * ICC_2pl(theta);
        //r = a * a * (1 - ICC(theta)) * ICC(theta);

        return r;
    }

    public String getItem() {
        return id + "," + field + "," + a + "," + b + "," + c;
    }

}
