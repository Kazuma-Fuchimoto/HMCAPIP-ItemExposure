package logic;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;

import util.score.ExposureCounter;

public class MinimumExposureTests extends ArrayList<ArrayList<BitSet>> {
    public double alpha =0.3;

    @Override
    public boolean add(ArrayList<BitSet> e){
        int targetsize = e.size();
        int size = this.size();
        int index=-1;
        for(int i = 0;i<size;i++){
            ArrayList<BitSet> tmp = this.get(i);
            if(tmp.size()==targetsize){
                index =i;
            }
        }
        if(index >-1){
            ExposureCounter es = new ExposureCounter();
            ArrayList<BitSet> indc = this.get(index);
            if(es.Score(indc)>es.Score(e)){
                this.remove(index);
                super.add(e);
            }
        }else{
            super.add(e);
        }
        this.matching();
        return true;
    }

    public boolean addAll(ArrayList<ArrayList<BitSet>> sets){
        for(int i =0;i<sets.size();i++){
            ArrayList<BitSet> e = sets.get(i);
            this.add(e);
        }
        this.matching();
        return true;
    }

    public boolean addAlll(ArrayList<UniformTests> sets){
        for(int i =0;i<sets.size();i++){
            ArrayList<BitSet> e = sets.get(i);
            this.add(e);
        }
        this.matching();
        return true;
    }


    private class SizeComparator implements Comparator<ArrayList<BitSet>>{
        @Override
        public int compare(ArrayList<BitSet> o1, ArrayList<BitSet> o2) {
            // TODO 自動生成されたメソッド・スタブ
            return -o1.size()+o2.size();
        }
    }

    private class RateComparator implements Comparator<ArrayList<BitSet>>{
        @Override
        public int compare(ArrayList<BitSet> o1, ArrayList<BitSet> o2) {
            // TODO 自動生成されたメソッド・スタブ
            ExposureCounter es = new ExposureCounter();
            int o1s = o1.size();
            double o1c = es.Score(o1);
            double o1r = o1c/o1s;

            int o2s = o2.size();
            double o2c = es.Score(o2);
            double o2r = o2c/o2s;
            int r =0;
            if(o1r-o2r>0){
                r=1;
            }else if(o1r-o2r==0){
                r=0;
            }else if(o1r-o2r<0){
                r=-1;
            }
            return -r;
        }
    }

    private void matching(){
        Collections.sort(this, new SizeComparator());
        int size = this.size();
        if(size !=0){
            int targetsize =(int) Math.floor(this.get(0).size()*alpha);
            for(int i =size-1;i>=0;i--){
                int tmpsize = this.get(i).size();
                if(tmpsize<targetsize){
                    this.remove(i);
                }
            }
        }
        Collections.sort(this, new RateComparator());
    }
}
