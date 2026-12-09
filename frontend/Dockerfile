# Build and runtime stages use Swiggy ECR mirrors of node and nginx
# (Apollo-approved bases - public Docker Hub images are blocked).
FROM 157529275398.dkr.ecr.ap-southeast-1.amazonaws.com/ci-libraries/docker/library/node:22-alpine AS build
ARG VITE_API_BASE=http://localhost:8090
ENV VITE_API_BASE=$VITE_API_BASE
WORKDIR /app
COPY package.json ./
RUN npm install
COPY . .
RUN npm run build

FROM 157529275398.dkr.ecr.ap-southeast-1.amazonaws.com/ci-libraries/docker/library/nginx:1.29.4-alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
