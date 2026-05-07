package org.example.util;

import java.util.ArrayList;
import java.util.List;

public class TypeUtils {
    
    private TypeUtils() {
    }
    
    public static String internalNameToFqn(String internalName) {
        return internalName.replace('/', '.');
    }
    
    public static List<String> descriptorToParamTypes(String descriptor) {
        List<String> paramTypes = new ArrayList<>();
        int start = descriptor.indexOf('(') + 1;
        int end = descriptor.indexOf(')');
        
        int i = start;
        while (i < end) {
            int arrayDimensions = 0;
            while (descriptor.charAt(i) == '[') {
                arrayDimensions++;
                i++;
            }
            
            String type;
            char c = descriptor.charAt(i);
            if (c == 'L') {
                int semicolonIndex = descriptor.indexOf(';', i);
                type = descriptor.substring(i + 1, semicolonIndex).replace('/', '.');
                i = semicolonIndex + 1;
            } else {
                type = primitiveTypeToFqn(c);
                i++;
            }
            
            StringBuilder result = new StringBuilder(type);
            for (int d = 0; d < arrayDimensions; d++) {
                result.append("[]");
            }
            paramTypes.add(result.toString());
        }
        
        return paramTypes;
    }
    
    public static String descriptorToReturnType(String descriptor) {
        int returnStart = descriptor.indexOf(')') + 1;
        String returnDescriptor = descriptor.substring(returnStart);
        return descriptorToFqn(returnDescriptor);
    }
    
    public static String descriptorToFqn(String typeDescriptor) {
        int arrayDimensions = 0;
        int i = 0;
        while (i < typeDescriptor.length() && typeDescriptor.charAt(i) == '[') {
            arrayDimensions++;
            i++;
        }
        
        String type;
        if (i < typeDescriptor.length()) {
            char c = typeDescriptor.charAt(i);
            if (c == 'L') {
                type = typeDescriptor.substring(i + 1, typeDescriptor.length() - 1).replace('/', '.');
            } else {
                type = primitiveTypeToFqn(c);
            }
        } else {
            throw new IllegalArgumentException("Invalid type descriptor: " + typeDescriptor);
        }
        
        StringBuilder result = new StringBuilder(type);
        for (int d = 0; d < arrayDimensions; d++) {
            result.append("[]");
        }
        return result.toString();
    }
    
    private static String primitiveTypeToFqn(char c) {
        switch (c) {
            case 'I': return "int";
            case 'J': return "long";
            case 'Z': return "boolean";
            case 'B': return "byte";
            case 'S': return "short";
            case 'C': return "char";
            case 'F': return "float";
            case 'D': return "double";
            case 'V': return "void";
            default: throw new IllegalArgumentException("Unknown primitive type: " + c);
        }
    }
}