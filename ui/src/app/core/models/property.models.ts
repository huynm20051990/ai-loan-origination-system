export type PropertyType = 'SINGLE_FAMILY' | 'CONDO' | 'MULTI_FAMILY' | 'COMMERCIAL';
export type PropertyUsage = 'PRIMARY_RESIDENCE' | 'INVESTMENT';
export type OwnershipStatus = 'FREE_AND_CLEAR' | 'MORTGAGED' | 'INHERITED';

export interface AddressDto {
  street: string;
  city: string;
  state: string;
  zip: string;
  country: string;
}

export interface AddPropertyRequest {
  sellerId: string;
  address: AddressDto;
  propertyType: PropertyType;
  usage: PropertyUsage;
  ownershipStatus: OwnershipStatus;
  askingPrice: number;
  squareFootage: number;
  bedrooms: number;
  bathrooms: number;
  yearBuilt: number;
  description: string;
}

export interface UpdatePropertyRequest {
  address?: AddressDto;
  propertyType?: PropertyType;
  usage?: PropertyUsage;
  ownershipStatus?: OwnershipStatus;
  askingPrice?: number;
  squareFootage?: number;
  bedrooms?: number;
  bathrooms?: number;
  yearBuilt?: number;
  description?: string;
}

export interface PropertyResponse {
  propertyId: string;
  sellerId: string;
  address: AddressDto;
  propertyType: PropertyType;
  usage: PropertyUsage;
  ownershipStatus: OwnershipStatus;
  askingPrice: number;
  squareFootage: number;
  bedrooms: number;
  bathrooms: number;
  yearBuilt: number;
  description: string;
  createdAt: string;
}

export interface SemanticSearchResultResponse {
  propertyId: string;
  sellerId: string;
  address: AddressDto;
  propertyType: PropertyType;
  usage: PropertyUsage;
  ownershipStatus: OwnershipStatus;
  yearBuilt: number;
  askingPrice: number;
  bedrooms: number;
  bathrooms: number;
  squareFootage: number;
  description: string;
  createdAt: string;
  relevanceScore: number;
}

export interface PropertySearchResult {
  property: PropertyResponse;
  relevanceScore: number;
  snippet?: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
