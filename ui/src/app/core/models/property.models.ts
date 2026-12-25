export type PropertyType = 'SINGLE_FAMILY' | 'CONDO' | 'MULTI_FAMILY' | 'COMMERCIAL';
export type PropertyUsage = 'PRIMARY_RESIDENCE' | 'INVESTMENT';
export type OwnershipStatus = 'FREE_AND_CLEAR' | 'MORTGAGED' | 'INHERITED';

export interface AddPropertyRequest {
  sellerId: string;
  streetAddress: string;
  city: string;
  state: string;
  zipCode: string;
  propertyType: PropertyType;
  propertyUsage: PropertyUsage;
  ownershipStatus: OwnershipStatus;
  askingPrice: string;
  squareFootage: string;
  bedrooms: number;
  bathrooms: number;
  yearBuilt: number;
  description?: string;
}

export interface UpdatePropertyRequest {
  streetAddress?: string;
  city?: string;
  state?: string;
  zipCode?: string;
  propertyType?: PropertyType;
  propertyUsage?: PropertyUsage;
  ownershipStatus?: OwnershipStatus;
  askingPrice?: string;
  squareFootage?: string;
  bedrooms?: number;
  bathrooms?: number;
  yearBuilt?: number;
  description?: string;
}

export interface PropertyResponse {
  id: string;
  sellerId: string;
  streetAddress: string;
  city: string;
  state: string;
  zipCode: string;
  propertyType: PropertyType;
  propertyUsage: PropertyUsage;
  ownershipStatus: OwnershipStatus;
  askingPrice: string;
  squareFootage: string;
  bedrooms: number;
  bathrooms: number;
  yearBuilt: number;
  description?: string;
  createdAt: string;
  updatedAt: string;
}

export interface PropertySearchResult {
  property: PropertyResponse;
  relevanceScore: number;
  snippet?: string;
}
