package object;

import java.util.ArrayList;
import java.util.List;

// go: object.functionParameters
final class functionParameters extends ArrayList<FunctionParameter> {

    // go: object.functionParameters.defaultParamCount
    int defaultParamCount() {
        int count = 0;
        for (FunctionParameter p : this) {
            if (p.default_ != null) {
                count++;
            }
        }
        return count;
    }

    // go: object.functionParameters.mandatoryParams
    List<FunctionParameter> mandatoryParams() {
        List<FunctionParameter> params = new ArrayList<>();
        for (FunctionParameter p : this) {
            if (p.default_ == null) {
                params.add(p);
            }
        }
        return params;
    }

    // go: object.functionParameters.optionalParams
    List<FunctionParameter> optionalParams() {
        List<FunctionParameter> params = new ArrayList<>();
        for (FunctionParameter p : this) {
            if (p.default_ != null) {
                params.add(p);
            }
        }
        return params;
    }

    // go: object.functionParameters.separateDefaultParams
    separateDefaultParamsResult separateDefaultParams() {
        List<FunctionParameter> mandatory = new ArrayList<>();
        List<FunctionParameter> defaults = new ArrayList<>();
        for (FunctionParameter p : this) {
            if (p.default_ != null) {
                defaults.add(p);
            } else {
                mandatory.add(p);
            }
        }
        return new separateDefaultParamsResult(mandatory, defaults);
    }
}
