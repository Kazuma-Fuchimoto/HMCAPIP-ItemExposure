package logic;

import java.util.ArrayList;
import java.util.BitSet;

public class UniformTests extends ArrayList<BitSet> implements Comparable<UniformTests> {
    public UniformTests() {
        super();
    }

    @Override
    public boolean equals(Object o) {
        if (o.getClass() != this.getClass()) {
            return false;
        } else {
            return this.containsAll((UniformTests) o) && ((UniformTests) o).containsAll(this);
        }
    }

    @Override
    public int compareTo(UniformTests o) {
        return -this.size() + o.size();
    }
}
